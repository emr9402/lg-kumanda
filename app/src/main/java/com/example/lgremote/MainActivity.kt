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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val PERMISSION_ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFE50914),
                    secondary = Color(0xFF38BDF8),
                    background = Color(0xFF0F1115),
                    surface = Color(0xFF181C24)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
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
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("lg_remote_prefs", 0) }
    val client = remember {
        LgNetCastClient(
            tvIp = prefs.getString("tv_ip", "192.168.1.50").orEmpty(),
            savedPin = prefs.getString("tv_pin", "").orEmpty()
        )
    }

    var tvIp by remember { mutableStateOf(client.tvIp) }
    var pinCode by remember { mutableStateOf(client.savedPin) }
    var statusText by remember { mutableStateOf("TV IP girin veya Ara'ya basın") }
    var isConnected by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(RemoteTab.MOUSE) }
    var keyboardText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var lastVoiceText by remember { mutableStateOf("") }
    var mouseSensitivity by remember { mutableFloatStateOf(1.6f) }

    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            statusText = "TV'ye erişim için Yerel Ağ (Yakındaki Cihazlar) izni gerekli"
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 37) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                PERMISSION_ACCESS_LOCAL_NETWORK
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                localNetworkPermissionLauncher.launch(PERMISSION_ACCESS_LOCAL_NETWORK)
            }
        }
    }

    val isSpeechAvailable = remember {
        try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }
    }

    val speechRecognizer = remember(isSpeechAvailable) {
        if (isSpeechAvailable) {
            try {
                SpeechRecognizer.createSpeechRecognizer(context)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    val fallbackVoiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            .orEmpty()
        if (spoken.isNotBlank()) {
            lastVoiceText = spoken
            handleVoiceCommand(
                spoken = spoken,
                client = client,
                scope = scope,
                onStatus = { statusText = it },
                onOpenKeyboard = { selectedTab = RemoteTab.KEYBOARD }
            )
        }
    }

    DisposableEffect(speechRecognizer) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusText = "Dinliyorum... Komutunuzu söyleyin"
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
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    lastVoiceText = spoken
                    handleVoiceCommand(
                        spoken = spoken,
                        client = client,
                        scope = scope,
                        onStatus = { statusText = it },
                        onOpenKeyboard = { selectedTab = RemoteTab.KEYBOARD }
                    )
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
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Örn: Sesi aç, YouTube, Yaz belgesel")
        }
        if (speechRecognizer != null) {
            try {
                speechRecognizer.startListening(intent)
            } catch (_: Exception) {
                statusText = "Ses tanıma başlatılamadı"
            }
        } else {
            try {
                fallbackVoiceLauncher.launch(intent)
            } catch (_: Exception) {
                statusText = "Bu cihazda ses tanıma servisi yok; Klavye sekmesini kullanabilirsiniz"
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceListening() else statusText = "Sesli komut için mikrofon izni gerekli"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("LG Smart Kumanda", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = statusText,
                    fontSize = 12.sp,
                    color = if (isConnected) Color(0xFF4ADE80) else Color(0xFF94A3B8)
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = {
                    scope.launch {
                        val res = client.sendKey(LgKey.POWER)
                        statusText = if (res.success) "Kapatma komutu gönderildi" else res.message
                    }
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF3F1D24),
                    contentColor = Color(0xFFFCA5A5)
                )
            ) {
                Text("Kapat")
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = tvIp,
                        onValueChange = {
                            tvIp = it
                            client.tvIp = it
                        },
                        label = { Text("TV IP Adresi") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            statusText = "Ağda LG TV aranıyor..."
                            scope.launch {
                                val found = discoverWithMulticastLock(context, client)
                                if (found != null) {
                                    tvIp = found
                                    client.tvIp = found
                                    prefs.edit().putString("tv_ip", found).apply()
                                    statusText = "TV bulundu: $found"
                                } else {
                                    statusText = "Otomatik bulunamadı, IP'yi TV ağ ayarlarından yazın"
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "TV Ara")
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { if (it.length <= 6) pinCode = it },
                        label = { Text("6 Haneli Şifre") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            client.tvIp = tvIp
                            prefs.edit().putString("tv_ip", tvIp).apply()
                            scope.launch {
                                val res = client.requestPairingKey()
                                statusText = if (res.success) {
                                    "TV ekranında 6 haneli şifre göründü"
                                } else {
                                    "Kod istenemedi: ${res.message}"
                                }
                            }
                        }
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
                                statusText = if (res.success) "TV'ye bağlandı!" else "Eşleşme hatası: ${res.message}"
                            }
                        }
                    ) {
                        Text("Bağlan")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RemoteTab.entries.forEach { tab ->
                val active = selectedTab == tab
                Button(
                    onClick = { selectedTab = tab },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                        contentColor = if (active) Color.Black else Color.White
                    )
                ) {
                    Text(tab.title, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        when (selectedTab) {
            RemoteTab.MOUSE -> {
                TouchpadPanel(
                    sensitivity = mouseSensitivity,
                    onSensitivityChange = { mouseSensitivity = it },
                    onMove = { dx, dy -> scope.launch { client.moveMouse(dx, dy) } },
                    onClick = { scope.launch { client.clickMouse() } },
                    onKey = { key -> scope.launch { client.sendKey(key) } },
                    onOpenKeyboard = { selectedTab = RemoteTab.KEYBOARD }
                )
            }

            RemoteTab.REMOTE -> {
                RemoteControlPanel(
                    onKey = { key -> scope.launch { client.sendKey(key) } }
                )
            }

            RemoteTab.KEYBOARD -> {
                KeyboardPanel(
                    text = keyboardText,
                    onTextChange = { keyboardText = it },
                    onSend = {
                        val toSend = keyboardText
                        scope.launch {
                            val res = client.sendText(toSend)
                            statusText = if (res.success) "Metin TV'ye gönderildi" else res.message
                        }
                    },
                    onKey = { key -> scope.launch { client.sendKey(key) } }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isListening) "Dinleniyor..." else "Sesli Komut (TR)",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lastVoiceText.isBlank()) {
                            "Örn: \"Sesi 5 aç\", \"Sessiz\", \"YouTube\", \"Yaz kedi videoları\""
                        } else {
                            "Son komut: \"$lastVoiceText\""
                        },
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            startVoiceListening()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) Color(0xFF22C55E) else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(if (isListening) "Dinliyor" else "Konuş")
                }
            }
        }
    }
}

private suspend fun discoverWithMulticastLock(context: Context, client: LgNetCastClient): String? {
    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val lock = try {
        wifiManager?.createMulticastLock("lg_netcast_ssdp")?.apply {
            setReferenceCounted(true)
            acquire()
        }
    } catch (_: Exception) {
        null
    }
    return try {
        client.discoverTvIp()
    } finally {
        try {
            if (lock?.isHeld == true) lock.release()
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun TouchpadPanel(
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF141821))
                .border(1.dp, Color(0xFF2B3445), RoundedCornerShape(20.dp))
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
                        if (now - lastSendMs >= 35L) {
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TOUCHPAD", color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                Text(
                    "Parmağını kaydır: İmleç • Dokun: Tıkla",
                    color = Color(0xFF475569),
                    fontSize = 12.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { onKey(LgKey.BACK) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
            }
            OutlinedButton(onClick = { onKey(LgKey.HOME) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Home, contentDescription = "Home")
            }
            OutlinedButton(onClick = { onKey(LgKey.MY_APPS) }, modifier = Modifier.weight(1f)) {
                Text("Apps")
            }
            OutlinedButton(onClick = onOpenKeyboard, modifier = Modifier.weight(1f)) {
                Text("Klavye")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mouse Hızı", fontSize = 12.sp, color = Color(0xFF94A3B8))
            Slider(
                value = sensitivity,
                onValueChange = onSensitivityChange,
                valueRange = 0.6f..3.5f,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun RemoteControlPanel(onKey: (LgKey) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SES", fontSize = 12.sp, color = Color(0xFF94A3B8))
                FilledTonalButton(onClick = { onKey(LgKey.VOL_UP) }) {
                    Icon(Icons.Default.Add, contentDescription = "Ses Artır")
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { onKey(LgKey.MUTE) }) { Text("Sessiz") }
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(onClick = { onKey(LgKey.VOL_DOWN) }) { Text("—") }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledTonalIconButton(onClick = { onKey(LgKey.UP) }) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Yukarı")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { onKey(LgKey.LEFT) }) {
                        Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Sol")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onKey(LgKey.OK) },
                        shape = CircleShape,
                        modifier = Modifier.size(60.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalIconButton(onClick = { onKey(LgKey.RIGHT) }) {
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Sağ")
                    }
                }
                FilledTonalIconButton(onClick = { onKey(LgKey.DOWN) }) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Aşağı")
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("KANAL", fontSize = 12.sp, color = Color(0xFF94A3B8))
                FilledTonalButton(onClick = { onKey(LgKey.CH_UP) }) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Kanal Artır")
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { onKey(LgKey.HOME) }) { Text("Menü") }
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(onClick = { onKey(LgKey.CH_DOWN) }) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Kanal Azalt")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { onKey(LgKey.REWIND) }, modifier = Modifier.weight(1f)) { Text("<<") }
            OutlinedButton(onClick = { onKey(LgKey.PLAY) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Oynat")
            }
            OutlinedButton(onClick = { onKey(LgKey.PAUSE) }, modifier = Modifier.weight(1f)) { Text("||") }
            OutlinedButton(onClick = { onKey(LgKey.FAST_FORWARD) }, modifier = Modifier.weight(1f)) { Text(">>") }
        }
    }
}

@Composable
private fun KeyboardPanel(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onKey: (LgKey) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "YouTube veya TV arama kutusu açıkken metni yazıp Gönder'e basın.",
                fontSize = 12.sp,
                color = Color(0xFF94A3B8)
            )
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                label = { Text("TV'ye yazılacak metin") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() })
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onSend, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("TV'ye Gönder")
                }
                OutlinedButton(onClick = { onTextChange("") }) {
                    Text("Temizle")
                }
                FilledTonalButton(onClick = { onKey(LgKey.OK) }) {
                    Icon(Icons.Default.Check, contentDescription = "OK")
                }
            }
        }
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
                repeat(count) {
                    client.sendKey(LgKey.VOL_UP)
                    delay(120)
                }
                onStatus("Ses $count kademe artırıldı")
            }

            cmd.contains("sesi kıs") || cmd.contains("ses kıs") || cmd.contains("sesi azalt") -> {
                repeat(count) {
                    client.sendKey(LgKey.VOL_DOWN)
                    delay(120)
                }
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
                onStatus("Uygulamalar açıldı (YouTube'u seçin)")
            }

            cmd.contains("ana menü") || cmd.contains("menü") || cmd.contains("home") -> {
                client.sendKey(LgKey.HOME)
                onStatus("Ana menü açıldı")
            }

            cmd.contains("geri") -> {
                client.sendKey(LgKey.BACK)
                onStatus("Geri tuşuna basıldı")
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

            else -> {
                onStatus("Tanınmayan komut: \"$spoken\" — \"yaz ...\" ile metin yollayabilirsiniz")
            }
        }
    }
}
