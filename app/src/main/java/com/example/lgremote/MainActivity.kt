package com.example.lgremote

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val PERMISSION_ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

// Modern LG Bordo / Magenta + Saten Grafit Palet
private val LgMagenta = Color(0xFFE11D48)
private val LgPinkGlow = Color(0xFFFB7185)
private val LgBurgundyTop = Color(0xFF3A0D1D)
private val LgBurgundyDeep = Color(0xFF1A070F)
private val PadBlack = Color(0xFF06070A)
private val DeckSurface = Color(0xFF14171F)
private val ButtonSurface = Color(0xFF1E232F)
private val ButtonBorder = Color(0xFF2E3648)
private val AccentGreen = Color(0xFF22C55E)
private val TextWhite = Color(0xFFF8FAFC)
private val TextGray = Color(0xFF94A3B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = LgMagenta,
                    secondary = LgPinkGlow,
                    background = PadBlack,
                    surface = DeckSurface,
                    onBackground = TextWhite,
                    onSurface = TextWhite
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = PadBlack) {
                    LgModernRemoteApp()
                }
            }
        }
    }
}

@Composable
fun LgModernRemoteApp() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("lg_remote_prefs", 0) }

    val client = remember {
        LgNetCastClient(
            tvIp = prefs.getString("tv_ip", "").orEmpty(),
            savedPin = prefs.getString("tv_pin", "").orEmpty()
        )
    }

    var tvIp by remember { mutableStateOf(client.tvIp) }
    var pinCode by remember { mutableStateOf(client.savedPin) }
    var statusText by remember {
        mutableStateOf(if (client.tvIp.isBlank()) "Bağlanmak için yukarıdan LG Smart TV'ye dokun" else "Bağlı • ${client.tvIp}")
    }
    var isConnected by remember { mutableStateOf(client.tvIp.isNotBlank() && client.savedPin.length == 6) }

    var isMouseMode by remember { mutableStateOf(true) }
    var isTouchingPad by remember { mutableStateOf(false) }
    var mouseSensitivity by remember { mutableFloatStateOf(1.6f) }

    var showConnectDialog by remember { mutableStateOf(client.tvIp.isBlank()) }
    var showNumpadDialog by remember { mutableStateOf(false) }
    var showKeyboardDialog by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }

    var isListening by remember { mutableStateOf(false) }
    var lastVoiceText by remember { mutableStateOf("") }

    // Android 17 yerel ağ izni
    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) statusText = "TV için Yerel Ağ izni gerekli"
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 37) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                PERMISSION_ACCESS_LOCAL_NETWORK
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) localNetworkPermissionLauncher.launch(PERMISSION_ACCESS_LOCAL_NETWORK)
        }
    }

    // Sesli komut (GMS'siz Huawei dahil güvenli)
    val isSpeechAvailable = remember {
        try { SpeechRecognizer.isRecognitionAvailable(context) } catch (_: Exception) { false }
    }
    val speechRecognizer = remember(isSpeechAvailable) {
        if (isSpeechAvailable) {
            try { SpeechRecognizer.createSpeechRecognizer(context) } catch (_: Exception) { null }
        } else null
    }
    val fallbackVoiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
        if (spoken.isNotBlank()) {
            lastVoiceText = spoken
            handleVoiceCommand(spoken, client, scope, { statusText = it }, { showKeyboardDialog = true })
        }
    }

    DisposableEffect(speechRecognizer) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusText = "Dinliyorum... Komutunu söyle"
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                statusText = "Ses algılanamadı (Kod: $error)"
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    lastVoiceText = spoken
                    handleVoiceCommand(spoken, client, scope, { statusText = it }, { showKeyboardDialog = true })
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        speechRecognizer?.setRecognitionListener(listener)
        onDispose { speechRecognizer?.destroy() }
    }

    val startVoiceListening = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Örn: Sesi 5 aç, Sessiz, YouTube, Yaz belgesel")
        }
        if (speechRecognizer != null) {
            try { speechRecognizer.startListening(intent) } catch (_: Exception) { statusText = "Ses başlatılamadı" }
        } else {
            try { fallbackVoiceLauncher.launch(intent) } catch (_: Exception) { statusText = "Cihazda ses tanıma servisi yok" }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceListening() else statusText = "Mikrofon izni gerekli"
    }

    val sendKey: (LgKey) -> Unit = { key ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            val res = client.sendKey(key)
            if (!res.success) statusText = res.message
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PadBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. ÜST LG BORDO BAŞLIK ŞERİDİ
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(LgBurgundyTop, LgBurgundyDeep))
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Sol: TV Kapatma Butonu
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, LgMagenta.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            val res = client.sendKey(LgKey.POWER)
                            statusText = if (res.success) "TV kapatılıyor..." else res.message
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("⏻", color = LgPinkGlow, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }

            // Orta: "LG Smart TV ▾" Seçici
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .clickable { showConnectDialog = true }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isConnected) AccentGreen else LgMagenta)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "LG Smart TV",
                    color = TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(6.dp))
                Text("▾", color = TextGray, fontSize = 13.sp)
            }

            // Sağ: Bağlantı / Hız Ayarları
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .clickable { showConnectDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Ayarlar", tint = TextWhite, modifier = Modifier.size(20.dp))
            }
        }

        // 2. ORTA SİYAH EKRAN (MOUSE TOUCHPAD veya YÖN TUŞLARI)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(PadBlack)
        ) {
            if (isMouseMode) {
                var accumX by remember { mutableFloatStateOf(0f) }
                var accumY by remember { mutableFloatStateOf(0f) }
                var lastSendMs by remember { mutableLongStateOf(0L) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(mouseSensitivity) {
                            detectTapGestures(onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { client.clickMouse() }
                            })
                        }
                        .pointerInput(mouseSensitivity) {
                            detectDragGestures(
                                onDragStart = { isTouchingPad = true },
                                onDragEnd = {
                                    isTouchingPad = false
                                    accumX = 0f
                                    accumY = 0f
                                },
                                onDragCancel = {
                                    isTouchingPad = false
                                    accumX = 0f
                                    accumY = 0f
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                accumX += dragAmount.x * mouseSensitivity
                                accumY += dragAmount.y * mouseSensitivity
                                val now = System.currentTimeMillis()
                                if (now - lastSendMs >= 32L) {
                                    val dx = accumX.roundToInt()
                                    val dy = accumY.roundToInt()
                                    if (dx != 0 || dy != 0) {
                                        scope.launch { client.moveMouse(dx, dy) }
                                        accumX = 0f
                                        accumY = 0f
                                        lastSendMs = now
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Klasik LG Parlayan Pembe-Kırmızı Halka (Modernize edilmiş)
                    val ringColor by animateColorAsState(
                        targetValue = if (isTouchingPad) LgPinkGlow else LgMagenta,
                        label = "ring"
                    )
                    Box(
                        modifier = Modifier
                            .size(if (isTouchingPad) 92.dp else 82.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        ringColor.copy(alpha = if (isTouchingPad) 0.22f else 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(
                                width = if (isTouchingPad) 3.dp else 2.2.dp,
                                brush = Brush.sweepGradient(
                                    colors = listOf(LgMagenta, LgPinkGlow, Color.White.copy(alpha = 0.85f), LgMagenta)
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isTouchingPad) "•" else "OK",
                            color = TextWhite.copy(alpha = 0.55f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                // Yön Tuşları (D-Pad) Modu
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .clip(CircleShape)
                            .background(DeckSurface)
                            .border(1.5.dp, LgMagenta.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = { sendKey(LgKey.UP) },
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp).size(52.dp)
                        ) { Icon(Icons.Default.KeyboardArrowUp, "Yukarı", tint = TextWhite, modifier = Modifier.size(34.dp)) }

                        IconButton(
                            onClick = { sendKey(LgKey.DOWN) },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).size(52.dp)
                        ) { Icon(Icons.Default.KeyboardArrowDown, "Aşağı", tint = TextWhite, modifier = Modifier.size(34.dp)) }

                        IconButton(
                            onClick = { sendKey(LgKey.LEFT) },
                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(52.dp)
                        ) { Icon(Icons.Default.KeyboardArrowLeft, "Sol", tint = TextWhite, modifier = Modifier.size(34.dp)) }

                        IconButton(
                            onClick = { sendKey(LgKey.RIGHT) },
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(52.dp)
                        ) { Icon(Icons.Default.KeyboardArrowRight, "Sağ", tint = TextWhite, modifier = Modifier.size(34.dp)) }

                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(ButtonSurface)
                                .border(2.dp, LgMagenta, CircleShape)
                                .clickable { sendKey(LgKey.OK) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("OK", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        }
                    }
                }
            }

            // Siyah Alanın Üst Bilgi Satırı (Eski uygulamadaki kanal/durum yazısı yeri)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("★", color = if (isConnected) LgPinkGlow else TextGray, fontSize = 14.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (lastVoiceText.isNotBlank() && isListening) "Dinleniyor..." else statusText,
                    color = TextWhite.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Sağ Alt Hızlı Klavye İkonu (Eski uygulamadaki kamera ikonu yerinde)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ButtonSurface.copy(alpha = 0.9f))
                    .border(1.dp, ButtonBorder, RoundedCornerShape(12.dp))
                    .clickable { showKeyboardDialog = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("⌨ Klavye", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }

        // 3. ALT MODERN KUMANDA PANELİ (Ses - 6'lı Orta Tuşlar - Kanal)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(DeckSurface)
                .border(1.dp, ButtonBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // SOL: Büyük Modern LG Ses Rocker (+ / -)
                LgGlowRocker(
                    centerLabel = "SES",
                    onTopClick = { sendKey(LgKey.VOL_UP) },
                    onBottomClick = { sendKey(LgKey.VOL_DOWN) },
                    topContent = { Icon(Icons.Default.Add, "Ses Artır", tint = TextWhite, modifier = Modifier.size(28.dp)) },
                    bottomContent = { Text("—", color = TextWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                )

                // ORTA: 2x3 Türkçe Tuş Izgarası
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        LgDeckButton(label = "Ana Menü", onClick = { sendKey(LgKey.HOME) }) {
                            Icon(Icons.Default.Home, "Ana Menü", tint = TextWhite, modifier = Modifier.size(22.dp))
                        }
                        LgDeckButton(label = "Rakamlar", onClick = { showNumpadDialog = true }) {
                            Text("123", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        LgDeckButton(label = "Uygulamalar", onClick = { sendKey(LgKey.MY_APPS) }) {
                            Text("⊞", color = LgPinkGlow, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        LgDeckButton(label = "Geri", onClick = { sendKey(LgKey.BACK) }) {
                            Icon(Icons.Default.ArrowBack, "Geri", tint = TextWhite, modifier = Modifier.size(20.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        LgDeckButton(label = "Sessiz", onClick = { sendKey(LgKey.MUTE) }) {
                            Text("🔇", fontSize = 17.sp)
                        }
                        LgDeckButton(label = "Hızlı Menü", onClick = { sendKey(LgKey.QUICK_MENU) }) {
                            Text("☰", color = TextWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // SAĞ: Büyük Modern LG Kanal Rocker (▲ / ▼)
                LgGlowRocker(
                    centerLabel = "KNL",
                    onTopClick = { sendKey(LgKey.CH_UP) },
                    onBottomClick = { sendKey(LgKey.CH_DOWN) },
                    topContent = { Icon(Icons.Default.KeyboardArrowUp, "Kanal Artır", tint = TextWhite, modifier = Modifier.size(30.dp)) },
                    bottomContent = { Icon(Icons.Default.KeyboardArrowDown, "Kanal Azalt", tint = TextWhite, modifier = Modifier.size(30.dp)) }
                )
            }

            // 4. EN ALT BAR: Mouse / Yön Geçişi + Sesli Komut (Eski uygulamadaki imleç çubuğu)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ButtonSurface)
                        .border(1.dp, ButtonBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isMouseMode = !isMouseMode
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isMouseMode) "✛ Yön Tuşları" else "↖ Mouse Modu",
                        color = TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (isListening) listOf(AccentGreen, Color(0xFF15803D))
                                else listOf(LgMagenta, Color(0xFFBE123C))
                            )
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) startVoiceListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isListening) "● Dinliyorum..." else "🎤 Sesli Komut",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // 0-9 RAKAMLAR TUŞ TAKIMI PENCERESİ
    if (showNumpadDialog) {
        val rows = listOf(
            listOf("1" to LgKey.NUM_1, "2" to LgKey.NUM_2, "3" to LgKey.NUM_3),
            listOf("4" to LgKey.NUM_4, "5" to LgKey.NUM_5, "6" to LgKey.NUM_6),
            listOf("7" to LgKey.NUM_7, "8" to LgKey.NUM_8, "9" to LgKey.NUM_9)
        )
        AlertDialog(
            onDismissRequest = { showNumpadDialog = false },
            containerColor = DeckSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Rakamlar (0–9)", fontWeight = FontWeight.Bold, color = TextWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { (label, key) ->
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(ButtonSurface)
                                        .border(1.dp, ButtonBorder, CircleShape)
                                        .clickable { sendKey(key) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(ButtonSurface)
                                .border(1.dp, ButtonBorder, CircleShape)
                                .clickable { sendKey(LgKey.BACK) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.ArrowBack, "Geri", tint = TextGray) }

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(ButtonSurface)
                                .border(1.dp, ButtonBorder, CircleShape)
                                .clickable { sendKey(LgKey.NUM_0) },
                            contentAlignment = Alignment.Center
                        ) { Text("0", color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold) }

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(LgMagenta)
                                .clickable { sendKey(LgKey.OK) },
                            contentAlignment = Alignment.Center
                        ) { Text("OK", color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNumpadDialog = false }) { Text("Kapat", color = TextGray) }
            }
        )
    }

    // KLAVYE PENCERESİ (YouTube / Arama için)
    if (showKeyboardDialog) {
        AlertDialog(
            onDismissRequest = { showKeyboardDialog = false },
            containerColor = DeckSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("TV Klavyesi", fontWeight = FontWeight.Bold, color = TextWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "YouTube veya TV arama çubuğu açıkken yazıp Gönder'e bas.",
                        fontSize = 12.sp,
                        color = TextGray
                    )
                    OutlinedTextField(
                        value = keyboardText,
                        onValueChange = { keyboardText = it },
                        placeholder = { Text("Ne aramak istiyorsun?", color = TextGray) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            scope.launch {
                                val res = client.sendText(keyboardText)
                                statusText = if (res.success) "\"$keyboardText\" gönderildi" else res.message
                            }
                        })
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val res = client.sendText(keyboardText)
                                    statusText = if (res.success) "\"$keyboardText\" gönderildi" else res.message
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Send, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gönder")
                        }
                        OutlinedButton(onClick = { keyboardText = "" }, shape = RoundedCornerShape(12.dp)) {
                            Text("Sil")
                        }
                        FilledTonalIconButton(onClick = { sendKey(LgKey.OK) }) {
                            Icon(Icons.Default.Check, "OK", tint = AccentGreen)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKeyboardDialog = false }) { Text("Kapat", color = TextGray) }
            }
        )
    }

    // TV BAĞLANTI & MOUSE HIZI AYARLARI PENCERESİ
    if (showConnectDialog) {
        AlertDialog(
            onDismissRequest = { showConnectDialog = false },
            containerColor = DeckSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("LG Smart TV Bağlantısı", fontWeight = FontWeight.Bold, color = TextWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tvIp,
                            onValueChange = { tvIp = it; client.tvIp = it },
                            label = { Text("TV IP (ör. 192.168.1.35)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = {
                                statusText = "Ağda LG TV aranıyor..."
                                scope.launch {
                                    val found = discoverWithMulticastLock(context, client)
                                    if (found != null) {
                                        tvIp = found
                                        client.tvIp = found
                                        prefs.edit().putString("tv_ip", found).apply()
                                        statusText = "Bulundu: $found"
                                    } else {
                                        statusText = "Otomatik bulunamadı, IP'yi elle yaz"
                                    }
                                }
                            }
                        ) { Icon(Icons.Default.Refresh, "Ara") }
                    }

                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { if (it.length <= 6) pinCode = it },
                        label = { Text("6 Haneli Şifre") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                client.tvIp = tvIp
                                prefs.edit().putString("tv_ip", tvIp).apply()
                                scope.launch {
                                    val res = client.requestPairingKey()
                                    statusText = if (res.success) "TV ekranında 6 haneli şifre çıktı" else res.message
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Kod İste") }

                        Button(
                            onClick = {
                                client.tvIp = tvIp
                                prefs.edit().putString("tv_ip", tvIp).putString("tv_pin", pinCode).apply()
                                scope.launch {
                                    val res = client.pairWithPin(pinCode)
                                    isConnected = res.success
                                    if (res.success) {
                                        statusText = "Bağlı • $tvIp"
                                        showConnectDialog = false
                                    } else {
                                        statusText = "Hata: ${res.message}"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Bağlan") }
                    }

                    // Mouse Hız Ayarı
                    Column {
                        Text(
                            "Mouse Hızı: ${String.format(Locale.US, "%.1f", mouseSensitivity)}x",
                            fontSize = 12.sp,
                            color = TextGray
                        )
                        Slider(
                            value = mouseSensitivity,
                            onValueChange = { mouseSensitivity = it },
                            valueRange = 0.6f..3.5f
                        )
                    }
                    Text(statusText, fontSize = 11.sp, color = LgPinkGlow)
                }
            },
            confirmButton = {
                TextButton(onClick = { showConnectDialog = false }) { Text("Kapat", color = TextGray) }
            }
        )
    }
}

@Composable
private fun LgGlowRocker(
    centerLabel: String,
    onTopClick: () -> Unit,
    onBottomClick: () -> Unit,
    topContent: @Composable () -> Unit,
    bottomContent: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .width(74.dp)
            .height(198.dp)
            .clip(RoundedCornerShape(37.dp))
            .background(Color(0xFF0E1118))
            .border(1.dp, ButtonBorder, RoundedCornerShape(37.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF282F40), ButtonSurface)))
                .border(2.dp, LgMagenta.copy(alpha = 0.85f), CircleShape)
                .clickable { onTopClick() },
            contentAlignment = Alignment.Center
        ) { topContent() }

        Text(centerLabel, color = TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF282F40), ButtonSurface)))
                .border(2.dp, LgMagenta.copy(alpha = 0.85f), CircleShape)
                .clickable { onBottomClick() },
            contentAlignment = Alignment.Center
        ) { bottomContent() }
    }
}

@Composable
private fun LgDeckButton(
    label: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF262D3D), ButtonSurface)))
                .border(1.dp, ButtonBorder, CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) { icon() }

        Text(label, color = TextGray, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

private suspend fun discoverWithMulticastLock(context: Context, client: LgNetCastClient): String? {
    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val lock = try {
        wifiManager?.createMulticastLock("lg_netcast_ssdp")?.apply {
            setReferenceCounted(true)
            acquire()
        }
    } catch (_: Exception) { null }
    return try {
        client.discoverTvIp()
    } finally {
        try { if (lock?.isHeld == true) lock.release() } catch (_: Exception) {}
    }
}

private fun handleVoiceCommand(
    spoken: String,
    client: LgNetCastClient,
    scope: CoroutineScope,
    onStatus: (String) -> Unit,
    onOpenKeyboard: () -> Unit
) {
    val cmd = spoken.lowercase(Locale("tr", "TR")).trim()
    val count = Regex("\\d+").find(cmd)?.value?.toIntOrNull()?.coerceIn(1, 15) ?: 1

    scope.launch {
        when {
            cmd.startsWith("yaz ") || cmd.startsWith("ara ") -> {
                val query = cmd.substringAfter(" ").trim()
                if (query.isNotBlank()) {
                    val res = client.sendText(query)
                    onStatus(if (res.success) "\"$query\" TV'ye yazıldı" else res.message)
                }
            }
            cmd.contains("klavye") -> {
                onOpenKeyboard()
                onStatus("Klavye açıldı")
            }
            cmd.contains("sessiz") || cmd.contains("sesi kapat") -> {
                client.sendKey(LgKey.MUTE)
                onStatus("Sessize alındı")
            }
            cmd.contains("sesi aç") || cmd.contains("ses aç") || cmd.contains("sesi artır") -> {
                repeat(count) { client.sendKey(LgKey.VOL_UP); delay(120) }
                onStatus("Ses $count kademe artırıldı")
            }
            cmd.contains("sesi kıs") || cmd.contains("ses kıs") || cmd.contains("sesi azalt") -> {
                repeat(count) { client.sendKey(LgKey.VOL_DOWN); delay(120) }
                onStatus("Ses $count kademe kısıldı")
            }
            cmd.contains("sonraki kanal") || cmd.contains("kanal artır") || cmd.contains("kanal ileri") -> {
                client.sendKey(LgKey.CH_UP)
                onStatus("Sonraki kanala geçildi")
            }
            cmd.contains("önceki kanal") || cmd.contains("kanal azalt") || cmd.contains("kanal geri") -> {
                client.sendKey(LgKey.CH_DOWN)
                onStatus("Önceki kanala geçildi")
            }
            cmd.contains("youtube") || cmd.contains("uygulamalar") -> {
                client.sendKey(LgKey.MY_APPS)
                onStatus("Uygulamalar açıldı")
            }
            cmd.contains("ana menü") || cmd.contains("menü") || cmd.contains("home") -> {
                client.sendKey(LgKey.HOME)
                onStatus("Ana menü açıldı")
            }
            cmd.contains("geri") -> {
                client.sendKey(LgKey.BACK)
                onStatus("Geri gönderildi")
            }
            cmd.contains("tamam") || cmd.contains("seç") || cmd.contains("tıkla") -> {
                client.sendKey(LgKey.OK)
                onStatus("OK gönderildi")
            }
            cmd.contains("durdur") || cmd.contains("duraklat") -> {
                client.sendKey(LgKey.PAUSE)
                onStatus("Duraklatıldı")
            }
            cmd.contains("oynat") || cmd.contains("devam") -> {
                client.sendKey(LgKey.PLAY)
                onStatus("Oynatılıyor")
            }
            cmd.contains("kapat") -> {
                client.sendKey(LgKey.POWER)
                onStatus("TV kapatma komutu gönderildi")
            }
            else -> onStatus("Anlaşılmadı: \"$spoken\" (\"yaz ...\" deneyebilirsin)")
        }
    }
}
