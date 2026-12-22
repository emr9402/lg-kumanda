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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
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

// Modern Obsidian + LG Accent Paleti
private val BgDark = Color(0xFF090B10)
private val CardDark = Color(0xFF131722)
private val SurfaceElevated = Color(0xFF1B2130)
private val BorderSubtle = Color(0xFF262F42)
private val AccentCrimson = Color(0xFFFF2E55)
private val AccentCyan = Color(0xFF38BDF8)
private val AccentGreen = Color(0xFF22C55E)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF8B98B1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AccentCrimson,
                    secondary = AccentCyan,
                    background = BgDark,
                    surface = CardDark,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgDark
                ) {
                    LgRemoteApp()
                }
            }
        }
    }
}

private enum class RemoteTab(val title: String) {
    MOUSE("Mouse"),
    REMOTE("Kumanda"),
    KEYBOARD("Klavye")
}

@Composable
fun LgRemoteApp() {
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
        mutableStateOf(if (client.tvIp.isBlank()) "Bağlanmak için üstteki TV durumuna dokun" else "Hazır • ${client.tvIp}")
    }
    var isConnected by remember { mutableStateOf(client.tvIp.isNotBlank() && client.savedPin.length == 6) }
    var showConnectDialog by remember { mutableStateOf(client.tvIp.isBlank()) }

    var selectedTab by remember { mutableStateOf(RemoteTab.MOUSE) }
    var keyboardText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var lastVoiceText by remember { mutableStateOf("") }
    var mouseSensitivity by remember { mutableFloatStateOf(1.6f) }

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

    // Sesli komut kurulumu (GMS'siz Huawei dahil güvenli)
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
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull().orEmpty()
        if (spoken.isNotBlank()) {
            lastVoiceText = spoken
            handleVoiceCommand(spoken, client, scope, { statusText = it }, { selectedTab = RemoteTab.KEYBOARD })
        }
    }

    DisposableEffect(speechRecognizer) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusText = "Dinliyorum..."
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
                    handleVoiceCommand(spoken, client, scope, { statusText = it }, { selectedTab = RemoteTab.KEYBOARD })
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
            try { fallbackVoiceLauncher.launch(intent) } catch (_: Exception) { statusText = "Bu cihazda ses tanıma yok" }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceListening() else statusText = "Mikrofon izni gerekli"
    }

    val sendKeyWithHaptic: (LgKey) -> Unit = { key ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            val res = client.sendKey(key)
            if (!res.success) statusText = res.message
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF101522), BgDark, BgDark)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. ÜST BAR: Bağlantı Durum Hapı + Ayarlar + Güç Tuşu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(CardDark)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(50))
                        .clickable { showConnectDialog = true }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isConnected) AccentGreen else AccentCrimson)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isConnected) "LG Smart TV" else "TV Bağlı Değil",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Bağlantı Ayarları",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(10.dp))

                // Şık Yuvarlak Güç Tuşu
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2B131B))
                        .border(1.dp, AccentCrimson.copy(alpha = 0.5f), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                val res = client.sendKey(LgKey.POWER)
                                statusText = if (res.success) "TV kapatılıyor..." else res.message
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("⏻", color = AccentCrimson, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 2. MODERN HAP SEKME ÇUBUĞU (Segmented Control)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(CardDark)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RemoteTab.entries.forEach { tab ->
                    val active = selectedTab == tab
                    val bgColor by animateColorAsState(
                        targetValue = if (active) SurfaceElevated else Color.Transparent,
                        label = "tabBg"
                    )
                    val txtColor by animateColorAsState(
                        targetValue = if (active) TextPrimary else TextMuted,
                        label = "tabTxt"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(bgColor)
                            .then(
                                if (active) Modifier.border(1.dp, AccentCyan.copy(alpha = 0.35f), RoundedCornerShape(50))
                                else Modifier
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedTab = tab
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.title,
                            color = txtColor,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // 3. ANA KONTROL ALANI (Esnek yükseklik)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                when (selectedTab) {
                    RemoteTab.MOUSE -> TouchpadView(
                        sensitivity = mouseSensitivity,
                        onSensitivityChange = { mouseSensitivity = it },
                        onMove = { dx, dy -> scope.launch { client.moveMouse(dx, dy) } },
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { client.clickMouse() }
                        },
                        onKey = sendKeyWithHaptic,
                        onOpenKeyboard = { selectedTab = RemoteTab.KEYBOARD }
                    )

                    RemoteTab.REMOTE -> SleekRemoteView(onKey = sendKeyWithHaptic)

                    RemoteTab.KEYBOARD -> SleekKeyboardView(
                        text = keyboardText,
                        onTextChange = { keyboardText = it },
                        onSend = {
                            val toSend = keyboardText
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                val res = client.sendText(toSend)
                                statusText = if (res.success) "\"$toSend\" TV'ye gönderildi" else res.message
                            }
                        },
                        onKey = sendKeyWithHaptic
                    )
                }
            }

            // 4. ALT SESLİ KOMUT DOCK'U
            val micBorderColor by animateColorAsState(
                targetValue = if (isListening) AccentGreen else AccentCrimson.copy(alpha = 0.6f),
                label = "micBorder"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CardDark)
                    .border(1.dp, micBorderColor, RoundedCornerShape(24.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) startVoiceListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isListening) "Dinliyorum... Konuşun" else "Sesli Komut Ver",
                        color = if (isListening) AccentGreen else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (lastVoiceText.isBlank()) {
                            "\"Sesi 5 aç\" • \"YouTube\" • \"Yaz belgesel\""
                        } else {
                            "Son: \"$lastVoiceText\""
                        },
                        color = TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                if (isListening) listOf(AccentGreen, Color(0xFF16A34A))
                                else listOf(AccentCrimson, Color(0xFFFF5E7E))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isListening) "●" else "🎤", fontSize = 18.sp, color = Color.White)
                }
            }
        }
    }

    // TV BAĞLANTI & 6 HANELİ ŞİFRE PENCERESİ
    if (showConnectDialog) {
        AlertDialog(
            onDismissRequest = { showConnectDialog = false },
            containerColor = CardDark,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text("LG TV Bağlantısı", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Telefon ve TV aynı Wi-Fi'da olmalı. TV IP'sini otomatik ara veya elle yazıp Kod İste'ye bas.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = tvIp,
                            onValueChange = {
                                tvIp = it
                                client.tvIp = it
                            },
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
                                        statusText = "Otomatik bulunamadı, IP'yi elle yazın"
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Ara")
                        }
                    }

                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { if (it.length <= 6) pinCode = it },
                        label = { Text("TV Ekranındaki 6 Haneli Şifre") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                client.tvIp = tvIp
                                prefs.edit().putString("tv_ip", tvIp).apply()
                                scope.launch {
                                    val res = client.requestPairingKey()
                                    statusText = if (res.success) "TV ekranında 6 haneli şifre çıktı" else res.message
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Kod İste")
                        }
                        Button(
                            onClick = {
                                client.tvIp = tvIp
                                prefs.edit()
                                    .putString("tv_ip", tvIp)
                                    .putString("tv_pin", pinCode)
                                    .apply()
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
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Bağlan")
                        }
                    }

                    Text(statusText, fontSize = 11.sp, color = AccentCyan)
                }
            },
            confirmButton = {
                TextButton(onClick = { showConnectDialog = false }) {
                    Text("Kapat", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun TouchpadView(
    sensitivity: Float,
    onSensitivityChange: (Float) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClick: () -> Unit,
    onKey: (LgKey) -> Unit,
    onOpenKeyboard: () -> Unit
) {
    var accumX by remember { mutableFloatStateOf(0f) }
    var accumY by remember { mutableFloatStateOf(0f) }
    var lastSendMs by remember { mutableLongStateOf(0L) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Şık Parlak Kenarlı Cam Touchpad
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1D2538), Color(0xFF111622))
                    )
                )
                .border(1.5.dp, BorderSubtle, RoundedCornerShape(28.dp))
                .pointerInput(sensitivity) {
                    detectTapGestures(onTap = { onClick() })
                }
                .pointerInput(sensitivity) {
                    detectDragGestures(
                        onDragEnd = {
                            accumX = 0f
                            accumY = 0f
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        accumX += dragAmount.x * sensitivity
                        accumY += dragAmount.y * sensitivity
                        val now = System.currentTimeMillis()
                        if (now - lastSendMs >= 32L) {
                            val dx = accumX.roundToInt()
                            val dy = accumY.roundToInt()
                            if (dx != 0 || dy != 0) {
                                onMove(dx, dy)
                                accumX = 0f
                                accumY = 0f
                                lastSendMs = now
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(AccentCyan.copy(alpha = 0.25f))
                        .border(1.dp, AccentCyan.copy(alpha = 0.6f), CircleShape)
                )
                Text(
                    "DOKUNMATİK ALAN",
                    color = TextMuted.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
                Text(
                    "Kaydır: İmleç  •  Dokun: Tıkla",
                    color = TextMuted.copy(alpha = 0.45f),
                    fontSize = 11.sp
                )
            }
        }

        // Hızlı Kısayol Çubuğu
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillActionButton(modifier = Modifier.weight(1f), onClick = { onKey(LgKey.BACK) }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = TextPrimary)
            }
            PillActionButton(modifier = Modifier.weight(1f), onClick = { onKey(LgKey.HOME) }) {
                Icon(Icons.Default.Home, contentDescription = "Ana Menü", tint = TextPrimary)
            }
            PillActionButton(modifier = Modifier.weight(1f), onClick = { onKey(LgKey.MY_APPS) }) {
                Text("Apps", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            PillActionButton(modifier = Modifier.weight(1f), onClick = onOpenKeyboard) {
                Text("Klavye", color = AccentCyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Mouse Hız Ayarı
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Hız", fontSize = 12.sp, color = TextMuted, fontWeight = FontWeight.Medium)
            Slider(
                value = sensitivity,
                onValueChange = onSensitivityChange,
                valueRange = 0.6f..3.5f,
                colors = SliderDefaults.colors(
                    thumbColor = AccentCyan,
                    activeTrackColor = AccentCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            Text(
                "${String.format(Locale.US, "%.1f", sensitivity)}x",
                fontSize = 12.sp,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SleekRemoteView(onKey: (LgKey) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // BÜYÜK YUVARLAK D-PAD TEKERİ (Magic / Apple TV tarzı)
        Box(
            modifier = Modifier
                .size(216.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(SurfaceElevated, CardDark)
                    )
                )
                .border(1.5.dp, BorderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = { onKey(LgKey.UP) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(52.dp)
            ) {
                Icon(Icons.Default.KeyboardArrowUp, "Yukarı", tint = TextPrimary, modifier = Modifier.size(32.dp))
            }
            IconButton(
                onClick = { onKey(LgKey.DOWN) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .size(52.dp)
            ) {
                Icon(Icons.Default.KeyboardArrowDown, "Aşağı", tint = TextPrimary, modifier = Modifier.size(32.dp))
            }
            IconButton(
                onClick = { onKey(LgKey.LEFT) },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(52.dp)
            ) {
                Icon(Icons.Default.KeyboardArrowLeft, "Sol", tint = TextPrimary, modifier = Modifier.size(32.dp))
            }
            IconButton(
                onClick = { onKey(LgKey.RIGHT) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(52.dp)
            ) {
                Icon(Icons.Default.KeyboardArrowRight, "Sağ", tint = TextPrimary, modifier = Modifier.size(32.dp))
            }

            // Ortadaki Parlak OK Tuşu
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF283248), Color(0xFF1A2233))
                        )
                    )
                    .border(1.5.dp, AccentCyan.copy(alpha = 0.5f), CircleShape)
                    .clickable { onKey(LgKey.OK) },
                contentAlignment = Alignment.Center
            ) {
                Text("OK", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }

        // DİKEY SES & KANAL ÇUBUKLARI + ORTA KISAYOLLAR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ses Rocker
            VerticalRocker(
                label = "SES",
                onUp = { onKey(LgKey.VOL_UP) },
                onDown = { onKey(LgKey.VOL_DOWN) },
                topContent = { Icon(Icons.Default.Add, "Ses Artır", tint = TextPrimary) },
                bottomContent = { Text("—", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            )

            // Orta 3 Tuş (Geri, Home, Sessiz)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircleMiniButton(onClick = { onKey(LgKey.BACK) }) {
                        Icon(Icons.Default.ArrowBack, "Geri", tint = TextPrimary, modifier = Modifier.size(20.dp))
                    }
                    CircleMiniButton(onClick = { onKey(LgKey.HOME) }) {
                        Icon(Icons.Default.Home, "Home", tint = TextPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                PillActionButton(
                    modifier = Modifier.width(120.dp),
                    onClick = { onKey(LgKey.MUTE) }
                ) {
                    Text("Sessiz", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                PillActionButton(
                    modifier = Modifier.width(120.dp),
                    onClick = { onKey(LgKey.MY_APPS) }
                ) {
                    Text("YouTube / Apps", color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Kanal Rocker
            VerticalRocker(
                label = "KNL",
                onUp = { onKey(LgKey.CH_UP) },
                onDown = { onKey(LgKey.CH_DOWN) },
                topContent = { Icon(Icons.Default.KeyboardArrowUp, "Kanal Artır", tint = TextPrimary) },
                bottomContent = { Icon(Icons.Default.KeyboardArrowDown, "Kanal Azalt", tint = TextPrimary) }
            )
        }

        // Medya Çubuğu
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillActionButton(modifier = Modifier.weight(1f), onClick = { onKey(LgKey.REWIND) }) {
                Text("⏪", fontSize = 15.sp)
            }
            PillActionButton(modifier = Modifier.weight(1f), onClick = { onKey(LgKey.PLAY) }) {
                Icon(Icons.Default.PlayArrow, "Oynat", tint = TextPrimary)
            }
            PillActionButton(modifier = Modifier.weight(1f), onClick = { onKey(LgKey.PAUSE) }) {
                Text("⏸", fontSize = 15.sp)
            }
            PillActionButton(modifier = Modifier.weight(1f), onClick = { onKey(LgKey.FAST_FORWARD) }) {
                Text("⏩", fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun SleekKeyboardView(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onKey: (LgKey) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardDark)
            .border(1.dp, BorderSubtle, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("TV Klavyesi", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text(
            "YouTube veya tarayıcıda arama kutusu açıkken buraya yazıp Gönder'e dokun.",
            fontSize = 12.sp,
            color = TextMuted
        )
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            placeholder = { Text("Ne aramak istiyorsun?", color = TextMuted) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() })
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onSend,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Color.Black),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("TV'ye Gönder", fontWeight = FontWeight.Bold)
            }
            PillActionButton(
                modifier = Modifier.height(48.dp),
                onClick = { onTextChange("") }
            ) {
                Text("Sil", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
            }
            PillActionButton(
                modifier = Modifier.height(48.dp),
                onClick = { onKey(LgKey.OK) }
            ) {
                Icon(Icons.Default.Check, contentDescription = "OK", tint = AccentGreen)
            }
        }
    }
}

@Composable
private fun VerticalRocker(
    label: String,
    onUp: () -> Unit,
    onDown: () -> Unit,
    topContent: @Composable () -> Unit,
    bottomContent: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .width(68.dp)
            .height(156.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(CardDark)
            .border(1.dp, BorderSubtle, RoundedCornerShape(34.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable { onUp() },
            contentAlignment = Alignment.Center
        ) { topContent() }

        Text(label, fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable { onDown() },
            contentAlignment = Alignment.Center
        ) { bottomContent() }
    }
}

@Composable
private fun CircleMiniButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(CardDark)
            .border(1.dp, BorderSubtle, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun PillActionButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) { content() }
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
