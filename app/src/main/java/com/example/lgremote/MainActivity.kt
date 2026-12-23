package com.example.lgremote

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PERMISSION_ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

private val LgCrimson = Color(0xFFC81E45)
private val LgHeaderTop = Color(0xFF2B101A)
private val LgHeaderBottom = Color(0xFF140A0E)

private data class RemotePalette(
    val deckBg: Color,
    val surface: Color,
    val surfaceBorder: Color,
    val subtleBg: Color,
    val modalBg: Color,
    val textMain: Color,
    val textSub: Color,
    val iconTint: Color,
    val stripBg: Color,
    val touchpadBg: Color
)

private fun paletteFor(isDark: Boolean): RemotePalette = if (isDark) {
    RemotePalette(
        deckBg = Color(0xFF12141A),
        surface = Color(0xFF1D2028),
        surfaceBorder = Color(0xFF2E3340),
        subtleBg = Color(0xFF1A1D24),
        modalBg = Color(0xFF161920),
        textMain = Color(0xFFF1F5F9),
        textSub = Color(0xFF94A3B8),
        iconTint = Color(0xFFE2E8F0),
        stripBg = Color(0xFF181B22),
        touchpadBg = Color(0xFF0E1015)
    )
} else {
    RemotePalette(
        deckBg = Color(0xFFF2F4F8),
        surface = Color(0xFFFFFFFF),
        surfaceBorder = Color(0xFFDCE1EA),
        subtleBg = Color(0xFFE8ECF2),
        modalBg = Color(0xFFFFFFFF),
        textMain = Color(0xFF0F172A),
        textSub = Color(0xFF475569),
        iconTint = Color(0xFF1E293B),
        stripBg = Color(0xFFE7EBF1),
        touchpadBg = Color(0xFFE6EAF0)
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LgRemoteApp()
        }
    }
}

@Composable
fun LgRemoteApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("lg_remote_prefs", Context.MODE_PRIVATE) }

    var isDark by remember { mutableStateOf(prefs.getBoolean("is_dark", true)) }
    // "tv" = Menüler TV ekranında açılır, klavye sadece yazı gerekince; "phone" = Menüler ve klavye telefonda
    var menuMode by remember { mutableStateOf(prefs.getString("menu_mode", "tv") ?: "tv") }
    var tvIp by remember { mutableStateOf(prefs.getString("tv_ip", "").orEmpty()) }
    var pinCode by remember { mutableStateOf(prefs.getString("tv_pin", "").orEmpty()) }
    var mouseSpeed by remember { mutableFloatStateOf(prefs.getFloat("mouse_speed", 1.6f)) }

    val client = remember { LgNetCastClient(tvIp = tvIp, savedPin = pinCode) }

    var isConnected by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }
    var currentChannel by remember { mutableStateOf<TvChannel?>(null) }
    var channelList by remember { mutableStateOf<List<TvChannel>>(emptyList()) }
    var screenBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isLoadingChannel by remember { mutableStateOf(false) }
    var favChannels by remember {
        mutableStateOf(
            prefs.getStringSet("fav_channels", emptySet())
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet()
                ?: emptySet()
        )
    }

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showNumpad by remember { mutableStateOf(false) }
    var numBuffer by remember { mutableStateOf("") }

    // Tam ekran Dokunmatik Fare + Yön Tuşları çekmecesi (0 = Dokunmatik Fare, 1 = Yön Tuşları, sonsuz döngü)
    var showTouchpad by remember { mutableStateOf(false) }
    var touchpadPage by remember { mutableIntStateOf(0) }
    var swipeDirection by remember { mutableIntStateOf(1) }

    // Modallar
    var showSettings by remember { mutableStateOf(false) }
    var showVoiceModal by remember { mutableStateOf(false) }
    var showKeyboardModal by remember { mutableStateOf(false) }
    var keyboardAutoTriggered by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }
    var showPhoneChList by remember { mutableStateOf(false) }
    var showPhoneApps by remember { mutableStateOf(false) }
    var showPhoneInput by remember { mutableStateOf(false) }

    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("Örnek bir komuta dokun veya mikrofonla söyle:") }
    var lastTvKeyboardState by remember { mutableStateOf(false) }

    val palette = paletteFor(isDark)

    fun showToast(msg: String) {
        toastMessage = msg
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2000)
            toastMessage = null
        }
    }

    // Android 17 (One UI 9) için yerel ağ izni kontrolü
    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            showToast("TV için Yerel Ağ izni gerekli")
        }
    }

    suspend fun refreshTvState(includeChannels: Boolean = false) {
        if (!client.isPaired) return
        val cur = client.fetchCurrentChannel()
        if (cur != null) currentChannel = cur
        if (includeChannels || channelList.isEmpty()) {
            val list = client.fetchChannelList()
            if (list.isNotEmpty()) channelList = list
        }
        val imgBytes = client.fetchScreenImage()
        if (imgBytes != null) {
            val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
            if (bmp != null) screenBitmap = bmp.asImageBitmap()
        }
    }

    fun connectAndSave(ip: String, pin: String, silentOnFail: Boolean = false) {
        val cleanIp = ip.trim()
        val cleanPin = pin.trim()
        if (cleanIp.isBlank() || cleanPin.length != 6) {
            if (!silentOnFail) showToast("TV IP ve 6 haneli şifreyi girin")
            return
        }
        scope.launch {
            isConnecting = true
            client.tvIp = cleanIp
            client.savedPin = cleanPin
            // Kodu ve IP'yi hemen kalıcı hafızaya kaydet
            prefs.edit()
                .putString("tv_ip", cleanIp)
                .putString("tv_pin", cleanPin)
                .apply()
            val res = client.pairWithPin(cleanPin)
            isConnecting = false
            if (res.success) {
                isConnected = true
                showSettings = false
                showToast("LG Smart TV'ye bağlandı")
                refreshTvState(includeChannels = true)
            } else {
                isConnected = false
                if (!silentOnFail) showToast("Bağlanamadı: ${res.message}")
            }
        }
    }

    // Açılışta: Android 17 izni + kayıtlı IP & 6 haneli şifre varsa direkt TV'ye otomatik bağlan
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
        if (tvIp.isNotBlank() && pinCode.length == 6) {
            connectAndSave(tvIp, pinCode, silentOnFail = true)
        } else {
            showSettings = true
        }
    }

    // Bağlıyken arka planda canlı kanal, ekran görüntüsü ve TV klavye algılama döngüsü
    LaunchedEffect(isConnected, menuMode) {
        var tick = 0
        while (isConnected) {
            if (tick % 3 == 0) {
                val cur = client.fetchCurrentChannel()
                if (cur != null) currentChannel = cur
            }
            if (tick % 4 == 0) {
                val bytes = client.fetchScreenImage()
                if (bytes != null) {
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) screenBitmap = bmp.asImageBitmap()
                }
            }
            // TV'de yazı alanı açıldığında klavyeyi otomatik aç
            val kbActive = client.isKeyboardActive()
            if (kbActive && !lastTvKeyboardState && !showKeyboardModal) {
                keyboardAutoTriggered = true
                showKeyboardModal = true
            }
            lastTvKeyboardState = kbActive
            tick++
            delay(2500)
        }
    }

    fun sendKey(key: LgKey, feedback: String? = null, refreshAfter: Boolean = false) {
        scope.launch {
            if (!client.isPaired) {
                if (tvIp.isNotBlank() && pinCode.length == 6) {
                    client.tvIp = tvIp.trim()
                    val auth = client.pairWithPin(pinCode.trim())
                    if (!auth.success) {
                        showToast("Önce TV'ye bağlanın")
                        showSettings = true
                        return@launch
                    }
                    isConnected = true
                } else {
                    showToast("Önce Ayarlar'dan TV'ye bağlanın")
                    showSettings = true
                    return@launch
                }
            }
            if (refreshAfter) isLoadingChannel = true
            val res = client.sendKey(key)
            if (res.success) {
                if (feedback != null) showToast(feedback)
                if (refreshAfter) {
                    delay(700)
                    refreshTvState(includeChannels = false)
                }
            } else {
                showToast("Komut gönderilemedi")
            }
            isLoadingChannel = false
        }
    }

    fun switchToChannel(channel: TvChannel) {
        scope.launch {
            isLoadingChannel = true
            val res = client.changeChannel(channel)
            if (res.success) {
                currentChannel = channel
                showToast("${channel.major} ${channel.name}")
                delay(700)
                refreshTvState(includeChannels = false)
            } else {
                showToast("Kanal değiştirilemedi")
            }
            isLoadingChannel = false
        }
    }

    fun switchToChannelDigits(digits: String) {
        val clean = digits.filter { it.isDigit() }
        if (clean.isBlank()) return
        scope.launch {
            isLoadingChannel = true
            val match = channelList.firstOrNull { it.major.toString() == clean }
            val res = if (match != null) client.changeChannel(match) else client.sendChannelDigits(clean)
            if (res.success) {
                showToast("Kanal $clean")
                delay(800)
                refreshTvState(includeChannels = false)
            } else {
                showToast("Kanal gönderilemedi")
            }
            isLoadingChannel = false
        }
    }

    fun executeVoiceCommand(rawText: String) {
        val cmd = rawText.lowercase(Locale("tr", "TR")).trim()
        showVoiceModal = false
        when {
            cmd.startsWith("yaz ") || cmd.startsWith("ara ") -> {
                val query = rawText.substringAfter(" ").trim()
                if (query.isNotEmpty()) {
                    scope.launch {
                        val r = client.sendText(query)
                        showToast(if (r.success) "\"$query\" yazıldı" else "Metin gönderilemedi")
                    }
                }
            }
            cmd.contains("sessiz") -> sendKey(LgKey.MUTE, "Sessiz")
            cmd.contains("ses") && (cmd.contains("aç") || cmd.contains("artır") || cmd.contains("yükselt")) -> {
                val count = Regex("\\d+").find(cmd)?.value?.toIntOrNull()?.coerceIn(1, 15) ?: 2
                scope.launch {
                    repeat(count) {
                        client.sendKey(LgKey.VOL_UP)
                        delay(120)
                    }
                    showToast("Ses $count kademe açıldı")
                }
            }
            cmd.contains("ses") && (cmd.contains("kıs") || cmd.contains("azalt")) -> {
                val count = Regex("\\d+").find(cmd)?.value?.toIntOrNull()?.coerceIn(1, 15) ?: 2
                scope.launch {
                    repeat(count) {
                        client.sendKey(LgKey.VOL_DOWN)
                        delay(120)
                    }
                    showToast("Ses $count kademe kısıldı")
                }
            }
            cmd.contains("smart") -> {
                sendKey(LgKey.HOME, "Smart açıldı")
                touchpadPage = 0
                showTouchpad = true
            }
            cmd.contains("uygulama") || cmd.contains("youtube") -> sendKey(LgKey.MY_APPS, "Uygulamalar açıldı")
            cmd.contains("kanal") -> {
                val num = Regex("\\d+").find(cmd)?.value
                if (num != null) switchToChannelDigits(num) else sendKey(LgKey.CH_LIST, "Kanal Listesi")
            }
            cmd.contains("kapat") -> sendKey(LgKey.POWER, "TV Kapatıldı")
            cmd.contains("geri") -> sendKey(LgKey.BACK, "Geri")
            else -> showToast("Komut: $rawText")
        }
    }

    // Sesli komut (Huawei GMS'siz yedekli)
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
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) executeVoiceCommand(spoken)
    }

    fun startVoiceListening() {
        if (speechRecognizer != null) {
            isListening = true
            voiceStatus = "Dinliyorum..."
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            }
            speechRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { voiceStatus = "Konuşabilirsiniz..." }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { isListening = false }
                override fun onError(error: Int) {
                    isListening = false
                    voiceStatus = "Ses algılanamadı, tekrar deneyin."
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) executeVoiceCommand(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            try {
                speechRecognizer.startListening(intent)
            } catch (_: Exception) {
                isListening = false
                voiceStatus = "Mikrofon başlatılamadı."
            }
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            }
            try {
                fallbackVoiceLauncher.launch(intent)
            } catch (_: Exception) {
                voiceStatus = "Bu cihazda ses tanıma servisi bulunamadı."
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceListening() else voiceStatus = "Mikrofon izni verilmedi."
    }

    DisposableEffect(speechRecognizer) {
        onDispose { speechRecognizer?.destroy() }
    }

    BackHandler(enabled = showSettings || showVoiceModal || showKeyboardModal || showPhoneChList || showPhoneApps || showPhoneInput || showTouchpad || showNumpad) {
        when {
            showSettings -> showSettings = false
            showVoiceModal -> showVoiceModal = false
            showKeyboardModal -> showKeyboardModal = false
            showPhoneChList -> showPhoneChList = false
            showPhoneApps -> showPhoneApps = false
            showPhoneInput -> showPhoneInput = false
            showTouchpad -> showTouchpad = false
            showNumpad -> showNumpad = false
        }
    }

    MaterialTheme(
        colorScheme = if (isDark) {
            darkColorScheme(primary = LgCrimson, background = palette.deckBg, surface = palette.surface)
        } else {
            lightColorScheme(primary = LgCrimson, background = palette.deckBg, surface = palette.surface)
        }
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.deckBg
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.deckBg)
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. ÜST BAR
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(LgHeaderTop, LgHeaderBottom)))
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeaderIconButton(onClick = { sendKey(LgKey.POWER, "Güç komutu gönderildi") }) {
                            PowerIcon(color = Color(0xFFFDA4AF), size = 18.dp)
                        }

                        // TV Bağlantı Seçici
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.35f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .clickable { showSettings = true }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isConnecting -> Color(0xFFFBBF24)
                                            isConnected -> Color(0xFF34D399)
                                            else -> Color(0xFF64748B)
                                        }
                                    )
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isConnecting -> "Bağlanıyor..."
                                    isConnected -> "LG Smart TV"
                                    else -> "TV Bağlı Değil"
                                },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Hızlı Açık / Koyu Tema
                        HeaderIconButton(onClick = {
                            isDark = !isDark
                            prefs.edit().putBoolean("is_dark", isDark).apply()
                        }) {
                            ThemeIcon(isDark = isDark, color = Color(0xFFF1F5F9), size = 17.dp)
                        }

                        // Ayarlar
                        HeaderIconButton(onClick = { showSettings = true }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Ayarlar",
                                tint = Color(0xFFF1F5F9),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // 2. TV YAYIN EKRANI (Her iki temada da siyah gerçekçi TV çerçevesi)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color(0xFF050608))
                    ) {
                        // Canlı ekran görüntüsü varsa arka planda göster
                        val bmp = screenBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "TV Yayını",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                        }

                        // Üst Kanal Bilgi Şeridi
                        val cur = currentChannel
                        val isFav = cur != null && favChannels.contains(cur.major)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .background(Color.Black.copy(alpha = 0.62f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favori",
                                tint = if (isFav) Color(0xFFFBBF24) else Color(0xFF64748B),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        if (cur != null) {
                                            val updated = if (isFav) favChannels - cur.major else favChannels + cur.major
                                            favChannels = updated
                                            prefs.edit()
                                                .putStringSet("fav_channels", updated.map { it.toString() }.toSet())
                                                .apply()
                                        }
                                    }
                            )
                            val marqueeText = if (cur != null) {
                                buildString {
                                    append("${cur.major} ${cur.name}")
                                    if (cur.program.isNotBlank()) append(" — ${cur.program}")
                                }
                            } else if (isConnected) {
                                "LG Smart TV Bağlı"
                            } else {
                                "Bağlanmak için üstten LG Smart TV'ye dokunun"
                            }
                            Text(
                                text = marqueeText,
                                color = Color(0xFFF1F5F9),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .basicMarquee()
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = cur?.chType ?: "TV",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Orta Yayın Bilgisi veya Yükleniyor Halkası
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoadingChannel || isConnecting) {
                                CircularProgressIndicator(
                                    color = LgCrimson,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(44.dp)
                                )
                            } else if (bmp == null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (cur != null) "Kanal ${cur.major}" else if (isConnected) "Bağlı" else "Hazır",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = cur?.name ?: if (isConnected) "LG Smart TV" else "TV Bağlantısı Bekleniyor",
                                        color = Color(0xFFF8FAFC),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    if (!cur?.program.isNullOrBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = cur!!.program,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Alt Köşeler: Sesli Komut (Sol) + Ekranı Yenile/Kamera (Sağ)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF1C1F26).copy(alpha = 0.9f))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(9.dp))
                                    .clickable { showVoiceModal = true }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MicIcon(color = Color(0xFFFB7185), size = 14.dp)
                                Text(
                                    text = "Sesli Komut",
                                    color = Color(0xFFF1F5F9),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF1C1F26).copy(alpha = 0.9f))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(9.dp))
                                    .clickable {
                                        scope.launch {
                                            isLoadingChannel = true
                                            refreshTvState(includeChannels = false)
                                            isLoadingChannel = false
                                            showToast("TV ekranı yenilendi")
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                CameraIcon(color = Color(0xFFE2E8F0), size = 16.dp)
                            }
                        }
                    }

                    // 3. ALT KUMANDA PANELİ (Ana Kumanda veya Inline Rakamlar 0-9)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.deckBg)
                            .border(1.dp, palette.surfaceBorder.copy(alpha = 0.45f))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        if (!showNumpad) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Sol: Ses + / -
                                VerticalRocker(
                                    palette = palette,
                                    topContent = {
                                        Icon(Icons.Default.Add, "Ses Artır", tint = palette.iconTint, modifier = Modifier.size(22.dp))
                                    },
                                    centerText = "SES",
                                    bottomContent = {
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .height(2.2.dp)
                                                .background(palette.iconTint, RoundedCornerShape(2.dp))
                                        )
                                    },
                                    onTopClick = { sendKey(LgKey.VOL_UP) },
                                    onBottomClick = { sendKey(LgKey.VOL_DOWN) }
                                )

                                // Orta: 2x3 Yuvarlak Tuşlar
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Satır 1: Smart + Rakamlar
                                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                                        CircleRemoteButton(
                                            label = "Smart",
                                            palette = palette,
                                            onClick = {
                                                // Smart tuşu TV'de Smart menüsünü açar ve Dokunmatik Fareyi otomatik getirir
                                                sendKey(LgKey.HOME)
                                                touchpadPage = 0
                                                showTouchpad = true
                                            }
                                        ) {
                                            Icon(Icons.Default.Home, "Smart", tint = palette.iconTint, modifier = Modifier.size(20.dp))
                                        }
                                        CircleRemoteButton(
                                            label = "Rakamlar",
                                            palette = palette,
                                            onClick = {
                                                numBuffer = ""
                                                showNumpad = true
                                                if (channelList.isEmpty() && isConnected) {
                                                    scope.launch {
                                                        val list = client.fetchChannelList()
                                                        if (list.isNotEmpty()) channelList = list
                                                    }
                                                }
                                            }
                                        ) {
                                            Text("123", color = palette.iconTint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // Satır 2: Uygulamalar + Kanal Listesi
                                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                                        CircleRemoteButton(
                                            label = "Uygulamalar",
                                            palette = palette,
                                            onClick = {
                                                if (menuMode == "phone") {
                                                    showPhoneApps = true
                                                } else {
                                                    sendKey(LgKey.MY_APPS)
                                                }
                                            }
                                        ) {
                                            AppsGridIcon(color = palette.iconTint, size = 18.dp)
                                        }
                                        CircleRemoteButton(
                                            label = "Kanal Listesi",
                                            palette = palette,
                                            onClick = {
                                                if (menuMode == "phone") {
                                                    showPhoneChList = true
                                                    if (channelList.isEmpty() && isConnected) {
                                                        scope.launch {
                                                            val list = client.fetchChannelList()
                                                            if (list.isNotEmpty()) channelList = list
                                                        }
                                                    }
                                                } else {
                                                    sendKey(LgKey.CH_LIST)
                                                }
                                            }
                                        ) {
                                            ListIcon(color = palette.iconTint, size = 18.dp)
                                        }
                                    }

                                    // Satır 3: Sessiz (TV modu) / Klavye (Telefon modu) + Kaynak
                                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                                        CircleRemoteButton(
                                            label = if (menuMode == "phone") "Klavye" else "Sessiz",
                                            palette = palette,
                                            onClick = {
                                                if (menuMode == "phone") {
                                                    keyboardAutoTriggered = false
                                                    showKeyboardModal = true
                                                } else {
                                                    sendKey(LgKey.MUTE, "Sessiz")
                                                }
                                            }
                                        ) {
                                            if (menuMode == "phone") {
                                                KeyboardIcon(color = palette.iconTint, size = 19.dp)
                                            } else {
                                                MuteIcon(color = palette.iconTint, size = 18.dp)
                                            }
                                        }
                                        CircleRemoteButton(
                                            label = "Kaynak",
                                            palette = palette,
                                            onClick = {
                                                if (menuMode == "phone") {
                                                    showPhoneInput = true
                                                } else {
                                                    sendKey(LgKey.INPUT)
                                                }
                                            }
                                        ) {
                                            InputIcon(color = palette.iconTint, size = 18.dp)
                                        }
                                    }
                                }

                                // Sağ: Kanal ▲ / ▼
                                VerticalRocker(
                                    palette = palette,
                                    topContent = {
                                        Icon(Icons.Default.KeyboardArrowUp, "Kanal Yukarı", tint = palette.iconTint, modifier = Modifier.size(24.dp))
                                    },
                                    centerText = "KNL",
                                    bottomContent = {
                                        Icon(Icons.Default.KeyboardArrowDown, "Kanal Aşağı", tint = palette.iconTint, modifier = Modifier.size(24.dp))
                                    },
                                    onTopClick = { sendKey(LgKey.CH_UP, refreshAfter = true) },
                                    onBottomClick = { sendKey(LgKey.CH_DOWN, refreshAfter = true) }
                                )
                            }
                        } else {
                            // INLINE RAKAMLAR (0-9) + GERÇEK TV KANALI OTOMATİK TAMAMLAMA
                            NumpadDeck(
                                palette = palette,
                                numBuffer = numBuffer,
                                channels = channelList,
                                onDigit = { d -> if (numBuffer.length < 4) numBuffer += d },
                                onClear = { numBuffer = "" },
                                onBackspace = { if (numBuffer.isNotEmpty()) numBuffer = numBuffer.dropLast(1) },
                                onQuickView = {
                                    sendKey(LgKey.PREV_CH, "Önceki kanal", refreshAfter = true)
                                    showNumpad = false
                                },
                                onPickChannel = { ch ->
                                    switchToChannel(ch)
                                    showNumpad = false
                                },
                                onOk = {
                                    if (numBuffer.isNotBlank()) {
                                        switchToChannelDigits(numBuffer)
                                        showNumpad = false
                                    }
                                },
                                onClose = { showNumpad = false }
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // 4. ALT DOKUNMATİK PANEL TUTAMACI
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    touchpadPage = 0
                                    showTouchpad = true
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CursorIcon(color = Color(0xFFFB7185), size = 16.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Dokunmatik Panel",
                                color = palette.textMain,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 5. TAM EKRAN DOKUNMATİK FARE ↔ YÖN TUŞLARI ÇEKMECESİ (SONSUZ YATAY DÖNGÜ)
                AnimatedVisibility(
                    visible = showTouchpad,
                    enter = slideInVertically(initialOffsetY = { it }),
                    exit = slideOutVertically(targetOffsetY = { it })
                ) {
                    TouchpadAndDpadDrawer(
                        palette = palette,
                        page = touchpadPage,
                        swipeDirection = swipeDirection,
                        showKeyboardButton = menuMode == "phone",
                        mouseSpeed = mouseSpeed,
                        onSwitchPage = { dir ->
                            swipeDirection = dir
                            touchpadPage = (touchpadPage + 1) % 2
                        },
                        onClose = { showTouchpad = false },
                        onOpenKeyboard = {
                            keyboardAutoTriggered = false
                            showKeyboardModal = true
                        },
                        onOpenSettings = { showSettings = true },
                        onOpenVoice = { showVoiceModal = true },
                        onMoveMouse = { dx, dy ->
                            scope.launch { client.moveMouse(dx, dy) }
                        },
                        onClickMouse = {
                            scope.launch { client.clickMouse() }
                        },
                        onScrollWheel = { up ->
                            scope.launch { client.scrollWheel(up) }
                        },
                        onKey = { key, msg -> sendKey(key, msg) }
                    )
                }

                // TELEFON MODU MODALLARI
                if (showPhoneChList) {
                    BottomSheetOverlay(palette = palette, title = "TV Kanal Listesi", onClose = { showPhoneChList = false }) {
                        if (channelList.isEmpty()) {
                            Text(
                                text = "TV'den kanal listesi alınamadı veya TV bağlı değil.",
                                color = palette.textSub,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(channelList) { ch ->
                                    val selected = currentChannel?.major == ch.major
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) LgCrimson else palette.surface)
                                            .border(1.dp, if (selected) LgCrimson else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                            .clickable {
                                                showPhoneChList = false
                                                switchToChannel(ch)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ch.major.toString(),
                                            color = if (selected) Color.White else palette.textSub,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.width(42.dp)
                                        )
                                        Text(
                                            text = ch.name,
                                            color = if (selected) Color.White else palette.textMain,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showPhoneApps) {
                    BottomSheetOverlay(palette = palette, title = "Uygulamalar", onClose = { showPhoneApps = false }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PhoneActionTile("Smart Apps", palette, Modifier.weight(1f)) {
                                showPhoneApps = false
                                sendKey(LgKey.MY_APPS, "Uygulamalar açıldı")
                            }
                            PhoneActionTile("Smart Menü", palette, Modifier.weight(1f)) {
                                showPhoneApps = false
                                sendKey(LgKey.HOME, "Smart açıldı")
                                touchpadPage = 0
                                showTouchpad = true
                            }
                            PhoneActionTile("Hızlı Menü", palette, Modifier.weight(1f)) {
                                showPhoneApps = false
                                sendKey(LgKey.QUICK_MENU, "Hızlı Menü")
                            }
                        }
                    }
                }

                if (showPhoneInput) {
                    BottomSheetOverlay(palette = palette, title = "Giriş Kaynağı (Input)", onClose = { showPhoneInput = false }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    showPhoneInput = false
                                    sendKey(LgKey.INPUT, "Giriş listesi açıldı")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LgCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text("TV Kaynak Listesini Aç / Değiştir", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // KLAVYE MODALI
                if (showKeyboardModal) {
                    BottomSheetOverlay(
                        palette = palette,
                        title = if (keyboardAutoTriggered) "TV Yazı Girişi Algılandı" else "TV Klavyesi",
                        onClose = { showKeyboardModal = false }
                    ) {
                        OutlinedTextField(
                            value = keyboardText,
                            onValueChange = { keyboardText = it },
                            placeholder = { Text("TV'deki arama kutusuna yaz...", color = palette.textSub, fontSize = 13.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                val textToSend = keyboardText.trim()
                                if (textToSend.isNotEmpty()) {
                                    scope.launch {
                                        val r = client.sendText(textToSend)
                                        if (r.success) {
                                            showToast("Metin gönderildi")
                                            keyboardText = ""
                                            showKeyboardModal = false
                                        } else {
                                            showToast("Metin gönderilemedi")
                                        }
                                    }
                                }
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.textMain,
                                unfocusedTextColor = palette.textMain,
                                focusedBorderColor = LgCrimson,
                                unfocusedBorderColor = palette.surfaceBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val textToSend = keyboardText.trim()
                                    if (textToSend.isNotEmpty()) {
                                        scope.launch {
                                            val r = client.sendText(textToSend)
                                            if (r.success) {
                                                showToast("Metin gönderildi")
                                                keyboardText = ""
                                                showKeyboardModal = false
                                            } else {
                                                showToast("Metin gönderilemedi")
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LgCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("TV'ye Gönder", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            Box(
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.subtleBg)
                                    .clickable { keyboardText = "" }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Temizle", color = palette.textMain, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                // SESLİ KOMUT MODALI
                if (showVoiceModal) {
                    BottomSheetOverlay(palette = palette, title = "Sesli Komut", onClose = { showVoiceModal = false }) {
                        Text(voiceStatus, color = palette.textSub, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        val chips = listOf("Sesi 5 aç", "Sessiz", "Smart", "Uygulamalar", "Kanal 1", "Kapat")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            chips.forEach { cmd ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(palette.surface)
                                        .border(1.dp, palette.surfaceBorder, RoundedCornerShape(9.dp))
                                        .clickable { executeVoiceCommand(cmd) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(cmd, color = palette.textMain, fontSize = 12.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) startVoiceListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LgCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            MicIcon(color = Color.White, size = 15.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isListening) "Dinliyorum..." else "Mikrofonla Söyle",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // AYARLAR & BAĞLANTI MODALI
                if (showSettings) {
                    SettingsDialogOverlay(
                        palette = palette,
                        isDark = isDark,
                        menuMode = menuMode,
                        tvIp = tvIp,
                        pinCode = pinCode,
                        mouseSpeed = mouseSpeed,
                        isConnecting = isConnecting,
                        onThemeChange = { dark ->
                            isDark = dark
                            prefs.edit().putBoolean("is_dark", dark).apply()
                        },
                        onMenuModeChange = { mode ->
                            menuMode = mode
                            prefs.edit().putString("menu_mode", mode).apply()
                            showToast(if (mode == "tv") "Menüler TV ekranında açılacak" else "Menüler telefonda açılacak")
                        },
                        onIpChange = { tvIp = it },
                        onPinChange = { if (it.length <= 6) pinCode = it.filter { ch -> ch.isDigit() } },
                        onSpeedChange = { s ->
                            mouseSpeed = s
                            prefs.edit().putFloat("mouse_speed", s).apply()
                        },
                        onDiscover = {
                            scope.launch {
                                showToast("Ağda LG TV aranıyor...")
                                val found = discoverWithMulticastLock(context, client)
                                if (!found.isNullOrBlank()) {
                                    tvIp = found
                                    client.tvIp = found
                                    prefs.edit().putString("tv_ip", found).apply()
                                    showToast("TV bulundu: $found")
                                } else {
                                    showToast("TV otomatik bulunamadı, IP'yi elle girin")
                                }
                            }
                        },
                        onRequestCode = {
                            if (tvIp.isBlank()) {
                                showToast("Önce TV IP adresini girin")
                            } else {
                                scope.launch {
                                    client.tvIp = tvIp.trim()
                                    prefs.edit().putString("tv_ip", tvIp.trim()).apply()
                                    val r = client.requestPairingKey()
                                    showToast(if (r.success) "TV ekranında 6 haneli şifre gösterildi" else "Kod istenemedi: ${r.message}")
                                }
                            }
                        },
                        onConnect = { connectAndSave(tvIp, pinCode, silentOnFail = false) },
                        onClose = { showSettings = false }
                    )
                }

                // TOAST BİLDİRİMİ
                AnimatedVisibility(
                    visible = toastMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 24.dp, end = 24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF111318).copy(alpha = 0.94f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = toastMessage.orEmpty(),
                            color = Color(0xFFF8FAFC),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TouchpadAndDpadDrawer(
    palette: RemotePalette,
    page: Int,
    swipeDirection: Int,
    showKeyboardButton: Boolean,
    mouseSpeed: Float,
    onSwitchPage: (Int) -> Unit,
    onClose: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoice: () -> Unit,
    onMoveMouse: (Int, Int) -> Unit,
    onClickMouse: () -> Unit,
    onScrollWheel: (Boolean) -> Unit,
    onKey: (LgKey, String?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.deckBg)
    ) {
        // Üst Bar (Dokunmatik Panel / Yön Tuşları)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(LgHeaderTop, LgHeaderBottom)))
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(9.dp))
                    .clickable { onClose() }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.KeyboardArrowDown, "Kapat", tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Kumanda", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            Text(
                text = if (page == 0) "Dokunmatik Panel" else "Yön Tuşları",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showKeyboardButton) {
                    HeaderIconButton(size = 34.dp, onClick = onOpenKeyboard) {
                        KeyboardIcon(color = Color(0xFFF1F5F9), size = 16.dp)
                    }
                }
                HeaderIconButton(size = 34.dp, onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, "Ayarlar", tint = Color(0xFFF1F5F9), modifier = Modifier.size(16.dp))
                }
            }
        }

        // Sağa / Sola Sonsuz Geçiş Şeridi (Kaydırarak veya dokunarak anında geçiş)
        var stripDragAccum by remember { mutableFloatStateOf(0f) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.stripBg)
                .pointerInput(page) {
                    detectHorizontalDragGestures(
                        onDragStart = { stripDragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> stripDragAccum += dragAmount },
                        onDragEnd = {
                            if (abs(stripDragAccum) > 35f) {
                                onSwitchPage(if (stripDragAccum < 0f) 1 else -1)
                            }
                        }
                    )
                }
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowLeft,
                contentDescription = "Önceki",
                tint = palette.textSub,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onSwitchPage(-1) }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.clickable { onSwitchPage(1) }
            ) {
                Box(
                    modifier = Modifier
                        .width(if (page == 0) 20.dp else 7.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (page == 0) LgCrimson else palette.textSub.copy(alpha = 0.45f))
                )
                Box(
                    modifier = Modifier
                        .width(if (page == 1) 20.dp else 7.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (page == 1) LgCrimson else palette.textSub.copy(alpha = 0.45f))
                )
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "Sonraki",
                tint = palette.textSub,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onSwitchPage(1) }
            )
        }

        // Orta Alan: Dokunmatik Fare ↔ Yön Tuşları (Sonsuz Döngü Animasyonu)
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (swipeDirection >= 0) {
                    (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                } else {
                    (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                }
            },
            label = "touchpad_dpad_loop",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { currentPage ->
            if (currentPage == 0) {
                // DOKUNMATİK FARE (Sabit imleç, koordinat yazısı YOK, kenardan kaydırınca Yön Tuşlarına geçer)
                var accumX by remember { mutableFloatStateOf(0f) }
                var accumY by remember { mutableFloatStateOf(0f) }
                var edgeSwipeActive by remember { mutableStateOf(false) }
                var edgeDragTotal by remember { mutableFloatStateOf(0f) }
                var scrollAccum by remember { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.touchpadBg)
                        .pointerInput(mouseSpeed) {
                            detectTapGestures(onTap = { onClickMouse() })
                        }
                        .pointerInput(mouseSpeed) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    accumX = 0f
                                    accumY = 0f
                                    edgeDragTotal = 0f
                                    val edgePx = 42.dp.toPx()
                                    edgeSwipeActive = startOffset.x < edgePx || startOffset.x > (size.width - edgePx - 36.dp.toPx())
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (edgeSwipeActive) {
                                        edgeDragTotal += dragAmount.x
                                    } else {
                                        accumX += dragAmount.x * mouseSpeed
                                        accumY += dragAmount.y * mouseSpeed
                                        val dx = accumX.roundToInt()
                                        val dy = accumY.roundToInt()
                                        if (abs(dx) >= 2 || abs(dy) >= 2) {
                                            onMoveMouse(dx, dy)
                                            accumX -= dx
                                            accumY -= dy
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (edgeSwipeActive && abs(edgeDragTotal) > 65f) {
                                        onSwitchPage(if (edgeDragTotal < 0f) 1 else -1)
                                    }
                                    edgeSwipeActive = false
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Sabit Ortalanmış İmleç Amblemi (Parmağı takip etmez)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CursorIcon(color = palette.iconTint.copy(alpha = 0.85f), size = 40.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Kaydır: Hareket  ·  Dokun: Tıkla",
                            color = palette.textSub.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }

                    // Sağ Kenar Kaydırma Şeridi
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp)
                            .width(26.dp)
                            .height(180.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.surface.copy(alpha = 0.85f))
                            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(13.dp))
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { scrollAccum = 0f },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        scrollAccum += dragAmount
                                        if (abs(scrollAccum) > 36f) {
                                            onScrollWheel(scrollAccum < 0f)
                                            scrollAccum = 0f
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.textSub.copy(alpha = 0.5f))
                        )
                    }
                }
            } else {
                // YÖN TUŞLARI (D-Pad + Medya — Sağa veya sola kaydırınca sonsuz döngüyle Dokunmatik Fareye döner)
                var dpadDrag by remember { mutableFloatStateOf(0f) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.touchpadBg)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { dpadDrag = 0f },
                                onHorizontalDrag = { _, dragAmount -> dpadDrag += dragAmount },
                                onDragEnd = {
                                    if (abs(dpadDrag) > 55f) {
                                        onSwitchPage(if (dpadDrag < 0f) 1 else -1)
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // D-Pad 3x3
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DpadKeyButton(palette = palette, onClick = { onKey(LgKey.UP, null) }) {
                            Icon(Icons.Default.KeyboardArrowUp, "Yukarı", tint = palette.iconTint, modifier = Modifier.size(28.dp))
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DpadKeyButton(palette = palette, onClick = { onKey(LgKey.LEFT, null) }) {
                                Icon(Icons.Default.KeyboardArrowLeft, "Sol", tint = palette.iconTint, modifier = Modifier.size(28.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(LgCrimson)
                                    .clickable { onKey(LgKey.OK, null) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("OK", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                            DpadKeyButton(palette = palette, onClick = { onKey(LgKey.RIGHT, null) }) {
                                Icon(Icons.Default.KeyboardArrowRight, "Sağ", tint = palette.iconTint, modifier = Modifier.size(28.dp))
                            }
                        }
                        DpadKeyButton(palette = palette, onClick = { onKey(LgKey.DOWN, null) }) {
                            Icon(Icons.Default.KeyboardArrowDown, "Aşağı", tint = palette.iconTint, modifier = Modifier.size(28.dp))
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    // Medya ve Yardımcı Tuşlar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallPanelBtn("Sessiz", palette, Modifier.weight(1f)) { onKey(LgKey.MUTE, "Sessiz") }
                        SmallPanelBtn("Oynat", palette, Modifier.weight(1f)) { onKey(LgKey.PLAY, null) }
                        SmallPanelBtn("Duraklat", palette, Modifier.weight(1f)) { onKey(LgKey.PAUSE, null) }
                        SmallPanelBtn("Menü", palette, Modifier.weight(1f)) { onKey(LgKey.QUICK_MENU, null) }
                    }
                }
            }
        }

        // Alt Kontrol Çubuğu: Ses + / - | Sesli Komut | Geri
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.deckBg)
                .border(1.dp, palette.surfaceBorder.copy(alpha = 0.4f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(21.dp))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onKey(LgKey.VOL_DOWN, null) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(12.dp).height(2.dp).background(palette.iconTint, RoundedCornerShape(1.dp)))
                }
                Text("SES", color = palette.textSub, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onKey(LgKey.VOL_UP, null) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, "Ses Artır", tint = palette.iconTint, modifier = Modifier.size(18.dp))
                }
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(palette.surface)
                    .border(1.5.dp, LgCrimson.copy(alpha = 0.7f), CircleShape)
                    .clickable { onOpenVoice() },
                contentAlignment = Alignment.Center
            ) {
                MicIcon(color = Color(0xFFFB7185), size = 18.dp)
            }

            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(21.dp))
                    .clickable { onKey(LgKey.BACK, null) }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BackArrowIcon(color = palette.iconTint, size = 16.dp)
                Text("Geri", color = palette.textMain, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun NumpadDeck(
    palette: RemotePalette,
    numBuffer: String,
    channels: List<TvChannel>,
    onDigit: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onQuickView: () -> Unit,
    onPickChannel: (TvChannel) -> Unit,
    onOk: () -> Unit,
    onClose: () -> Unit
) {
    val matches = remember(numBuffer, channels) {
        if (numBuffer.isBlank()) emptyList()
        else channels.filter { it.major.toString().startsWith(numBuffer) }.take(8)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Girilen numara + Sil / Kapat
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = if (numBuffer.isBlank()) "Kanal numarası girin..." else numBuffer,
                    color = if (numBuffer.isBlank()) palette.textSub else palette.textMain,
                    fontSize = 15.sp,
                    fontWeight = if (numBuffer.isBlank()) FontWeight.Normal else FontWeight.Bold,
                    fontFamily = if (numBuffer.isBlank()) FontFamily.Default else FontFamily.Monospace
                )
            }
            SmallPanelBtn("Sil", palette, Modifier.width(56.dp), onClick = onBackspace)
            SmallPanelBtn("Kapat", palette, Modifier.width(64.dp), onClick = onClose)
        }

        // Gerçek TV kanal eşleşmeleri
        if (matches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                matches.forEach { ch ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(9.dp))
                            .clickable { onPickChannel(ch) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(ch.major.toString(), color = LgCrimson, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(ch.name, color = palette.textMain, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        rows.forEach { r ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                r.forEach { digit ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(10.dp))
                            .clickable { onDigit(digit) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(digit, color = palette.textMain, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.subtleBg)
                    .clickable { if (numBuffer.isNotEmpty()) onClear() else onQuickView() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (numBuffer.isNotEmpty()) "Temizle" else "Önceki",
                    color = palette.textMain,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(10.dp))
                    .clickable { onDigit("0") },
                contentAlignment = Alignment.Center
            ) {
                Text("0", color = palette.textMain, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(LgCrimson)
                    .clickable { onOk() },
                contentAlignment = Alignment.Center
            ) {
                Text("OK", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsDialogOverlay(
    palette: RemotePalette,
    isDark: Boolean,
    menuMode: String,
    tvIp: String,
    pinCode: String,
    mouseSpeed: Float,
    isConnecting: Boolean,
    onThemeChange: (Boolean) -> Unit,
    onMenuModeChange: (String) -> Unit,
    onIpChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onDiscover: () -> Unit,
    onRequestCode: () -> Unit,
    onConnect: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onClose)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.modalBg)
                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TV Bağlantısı ve Ayarlar", color = palette.textMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Kapat",
                    tint = palette.textSub,
                    modifier = Modifier.size(20.dp).clickable { onClose() }
                )
            }

            // Görünüm Teması
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Görünüm Teması", color = palette.textSub, fontSize = 11.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.subtleBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SegmentBtn("Koyu Tema", isDark, palette, Modifier.weight(1f)) { onThemeChange(true) }
                    SegmentBtn("Açık Tema", !isDark, palette, Modifier.weight(1f)) { onThemeChange(false) }
                }
            }

            // Menü ve Klavye Modu
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Menü ve Klavye Modu", color = palette.textSub, fontSize = 11.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.subtleBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SegmentBtn("TV Ekranında", menuMode == "tv", palette, Modifier.weight(1f)) { onMenuModeChange("tv") }
                    SegmentBtn("Telefonda", menuMode == "phone", palette, Modifier.weight(1f)) { onMenuModeChange("phone") }
                }
                Text(
                    text = if (menuMode == "tv") {
                        "Kanal listesi, kaynak ve uygulamalar TV ekranında açılır; klavye sadece yazı gerekince çıkar."
                    } else {
                        "Kanal listesi, kaynak, uygulamalar ve sabit klavye tuşları telefon ekranında açılır."
                    },
                    color = palette.textSub,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            // TV IP Adresi + Ara
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TV IP Adresi", color = palette.textSub, fontSize = 11.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = tvIp,
                        onValueChange = onIpChange,
                        placeholder = { Text("192.168.1.35", color = palette.textSub, fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.textMain,
                            unfocusedTextColor = palette.textMain,
                            focusedBorderColor = LgCrimson,
                            unfocusedBorderColor = palette.surfaceBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.subtleBg)
                            .clickable { onDiscover() }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Refresh, "TV Ara", tint = palette.iconTint, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // 6 Haneli Şifre
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("6 Haneli Şifre (Kaydedilir, açılışta otomatik bağlanır)", color = palette.textSub, fontSize = 11.sp)
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = onPinChange,
                    placeholder = { Text("482910", color = palette.textSub, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.textMain,
                        unfocusedTextColor = palette.textMain,
                        focusedBorderColor = LgCrimson,
                        unfocusedBorderColor = palette.surfaceBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Mouse Hızı
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Mouse Hızı", color = palette.textSub, fontSize = 11.sp)
                    Text(String.format(Locale.US, "%.1fx", mouseSpeed), color = palette.textMain, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Slider(
                    value = mouseSpeed,
                    onValueChange = onSpeedChange,
                    valueRange = 0.6f..3.5f,
                    colors = SliderDefaults.colors(thumbColor = LgCrimson, activeTrackColor = LgCrimson)
                )
            }

            // Kod İste + Bağlan
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.subtleBg)
                        .clickable { onRequestCode() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Kod İste", color = palette.textMain, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Button(
                    onClick = onConnect,
                    enabled = !isConnecting,
                    colors = ButtonDefaults.buttonColors(containerColor = LgCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(42.dp)
                ) {
                    Text(if (isConnecting) "Bağlanıyor..." else "Bağlan", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun BottomSheetOverlay(
    palette: RemotePalette,
    title: String,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(palette.modalBg)
                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = palette.textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Kapat",
                    color = palette.textSub,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onClose() }.padding(4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun VerticalRocker(
    palette: RemotePalette,
    topContent: @Composable () -> Unit,
    centerText: String,
    bottomContent: @Composable () -> Unit,
    onTopClick: () -> Unit,
    onBottomClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(66.dp)
            .height(198.dp)
            .clip(RoundedCornerShape(33.dp))
            .background(palette.surface)
            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(33.dp))
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .border(1.2.dp, LgCrimson.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onTopClick),
            contentAlignment = Alignment.Center
        ) {
            topContent()
        }
        Text(centerText, color = palette.textSub, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .border(1.2.dp, LgCrimson.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onBottomClick),
            contentAlignment = Alignment.Center
        ) {
            bottomContent()
        }
    }
}

@Composable
private fun CircleRemoteButton(
    label: String,
    palette: RemotePalette,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.surface)
                .border(1.dp, palette.surfaceBorder, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = palette.textSub, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DpadKeyButton(
    palette: RemotePalette,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SmallPanelBtn(
    text: String,
    palette: RemotePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surface)
            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = palette.textMain, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PhoneActionTile(
    title: String,
    palette: RemotePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(title, color = palette.textMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SegmentBtn(
    text: String,
    selected: Boolean,
    palette: RemotePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) LgCrimson else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else palette.textSub,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun HeaderIconButton(
    size: Dp = 38.dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private suspend fun discoverWithMulticastLock(context: Context, client: LgNetCastClient): String? {
    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val lock = try {
        wifiManager?.createMulticastLock("lg_remote_ssdp")?.apply {
            setReferenceCounted(true)
            acquire()
        }
    } catch (_: Exception) {
        null
    }
    return try {
        client.discoverTvIp(3000)
    } finally {
        try {
            if (lock?.isHeld == true) lock.release()
        } catch (_: Exception) {
        }
    }
}

// ---------- İNCE ÇİZGİLİ ÖZEL VEKTÖR İKONLAR (Ek Gradle bağımlılığı gerektirmez) ----------

@Composable
private fun PowerIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.11f
        val inset = sw * 1.1f
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        drawLine(
            color = color,
            start = Offset(this.size.width / 2f, inset * 0.6f),
            end = Offset(this.size.width / 2f, this.size.height * 0.48f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ThemeIcon(isDark: Boolean, color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.11f
        val r = this.size.minDimension * 0.34f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        if (isDark) {
            // Hilal (Koyu mod aktif)
            drawArc(
                color = color,
                startAngle = 35f,
                sweepAngle = 245f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
        } else {
            // Güneş (Açık mod aktif)
            drawCircle(color = color, radius = r * 0.7f, center = Offset(cx, cy), style = Stroke(width = sw))
            val ray1 = r * 1.05f
            val ray2 = r * 1.38f
            for (angle in listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)) {
                val rad = Math.toRadians(angle)
                drawLine(
                    color = color,
                    start = Offset(cx + (ray1 * kotlin.math.cos(rad)).toFloat(), cy + (ray1 * kotlin.math.sin(rad)).toFloat()),
                    end = Offset(cx + (ray2 * kotlin.math.cos(rad)).toFloat(), cy + (ray2 * kotlin.math.sin(rad)).toFloat()),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun MicIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.11f
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.34f, h * 0.1f),
            size = Size(w * 0.32f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = sw)
        )
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.18f, h * 0.28f),
            size = Size(w * 0.64f, h * 0.44f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        drawLine(color, Offset(w * 0.5f, h * 0.72f), Offset(w * 0.5f, h * 0.9f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.32f, h * 0.9f), Offset(w * 0.68f, h * 0.9f), sw, StrokeCap.Round)
    }
}

@Composable
private fun CameraIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.1f
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.1f, h * 0.26f),
            size = Size(w * 0.8f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = sw)
        )
        drawCircle(color = color, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.54f), style = Stroke(width = sw))
    }
}

@Composable
private fun AppsGridIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.1f
        val box = this.size.width * 0.34f
        val gap = this.size.width * 0.14f
        val start = (this.size.width - (box * 2 + gap)) / 2f
        val offsets = listOf(
            Offset(start, start),
            Offset(start + box + gap, start),
            Offset(start, start + box + gap),
            Offset(start + box + gap, start + box + gap)
        )
        offsets.forEach { o ->
            drawRoundRect(color, o, Size(box, box), CornerRadius(3f, 3f), style = Stroke(width = sw))
        }
    }
}

@Composable
private fun ListIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.11f
        val w = this.size.width
        val h = this.size.height
        for (y in listOf(0.25f, 0.5f, 0.75f)) {
            drawCircle(color = color, radius = sw * 0.65f, center = Offset(w * 0.18f, h * y))
            drawLine(color, Offset(w * 0.36f, h * y), Offset(w * 0.86f, h * y), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun MuteIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.1f
        val w = this.size.width
        val h = this.size.height
        val speaker = Path().apply {
            moveTo(w * 0.12f, h * 0.38f)
            lineTo(w * 0.32f, h * 0.38f)
            lineTo(w * 0.52f, h * 0.2f)
            lineTo(w * 0.52f, h * 0.8f)
            lineTo(w * 0.32f, h * 0.62f)
            lineTo(w * 0.12f, h * 0.62f)
            close()
        }
        drawPath(speaker, color = color, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(color, Offset(w * 0.68f, h * 0.35f), Offset(w * 0.9f, h * 0.65f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.9f, h * 0.35f), Offset(w * 0.68f, h * 0.65f), sw, StrokeCap.Round)
    }
}

@Composable
private fun KeyboardIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.1f
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.08f, h * 0.22f),
            size = Size(w * 0.84f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            style = Stroke(width = sw)
        )
        drawLine(color, Offset(w * 0.3f, h * 0.62f), Offset(w * 0.7f, h * 0.62f), sw, StrokeCap.Round)
        for (x in listOf(0.25f, 0.42f, 0.58f, 0.75f)) {
            drawCircle(color, sw * 0.6f, Offset(w * x, h * 0.42f))
        }
    }
}

@Composable
private fun InputIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.1f
        val w = this.size.width
        val h = this.size.height
        val box = Path().apply {
            moveTo(w * 0.46f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.82f)
            lineTo(w * 0.46f, h * 0.82f)
        }
        drawPath(box, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(color, Offset(w * 0.14f, h * 0.5f), Offset(w * 0.62f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.46f, h * 0.34f), Offset(w * 0.62f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.46f, h * 0.66f), Offset(w * 0.62f, h * 0.5f), sw, StrokeCap.Round)
    }
}

@Composable
private fun CursorIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.2f, h * 0.12f)
            lineTo(w * 0.82f, h * 0.52f)
            lineTo(w * 0.52f, h * 0.58f)
            lineTo(w * 0.42f, h * 0.88f)
            close()
        }
        drawPath(p, color = color)
    }
}

@Composable
private fun BackArrowIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.12f
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.82f, h * 0.5f), Offset(w * 0.2f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.45f, h * 0.24f), Offset(w * 0.2f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.45f, h * 0.76f), Offset(w * 0.2f, h * 0.5f), sw, StrokeCap.Round)
    }
}
