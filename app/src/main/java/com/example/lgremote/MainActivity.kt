package com.example.lgremote

import android.Manifest
import android.app.Activity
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val PERMISSION_ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

private val LgCrimson = Color(0xFFC81E45)
private val LgCrimsonPressed = Color(0xFFA31838)
private val TvFrameBg = Color(0xFF06070A)
private val TvBezelBorder = Color(0xFF1E222A)
private val TvOverlayPill = Color(0xFF14171D)
private val TvTextLight = Color(0xFFF3F4F6)
private val TvTextMuted = Color(0xFF9CA3AF)
private val StatusAmber = Color(0xFFD97706)
private val StatusAmberBright = Color(0xFFF59E0B)
private val StatusGreenDark = Color(0xFF22C55E)
private val StatusGreenLight = Color(0xFF16A34A)
private val StarGold = Color(0xFFEAB308)

private data class RemotePalette(
    val isDark: Boolean,
    val windowBg: Color,
    val deckBg: Color,
    val surface: Color,
    val surfacePressed: Color,
    val surfaceBorder: Color,
    val subtleBg: Color,
    val subtlePressed: Color,
    val modalBg: Color,
    val modalCardBg: Color,
    val headerIconBg: Color,
    val headerIconBorder: Color,
    val textMain: Color,
    val textSub: Color,
    val textMuted: Color,
    val iconTint: Color,
    val stripBg: Color,
    val touchpadBg: Color,
    val touchpadDot: Color,
    val divider: Color,
    val accentSoft: Color,
    val accentText: Color,
    val connectedDot: Color,
    val toastBg: Color,
    val toastBorder: Color,
    val toastText: Color
)

private fun paletteFor(isDark: Boolean): RemotePalette = if (isDark) {
    RemotePalette(
        isDark = true,
        windowBg = Color(0xFF0D0F13),
        deckBg = Color(0xFF14171D),
        surface = Color(0xFF1D212A),
        surfacePressed = Color(0xFF282E3A),
        surfaceBorder = Color(0xFF2B313D),
        subtleBg = Color(0xFF1A1E26),
        subtlePressed = Color(0xFF242A35),
        modalBg = Color(0xFF15181F),
        modalCardBg = Color(0xFF1E222B),
        headerIconBg = Color(0xFF1A1E26),
        headerIconBorder = Color(0xFF2A303C),
        textMain = Color(0xFFF3F4F6),
        textSub = Color(0xFF9CA3AF),
        textMuted = Color(0xFF6B7280),
        iconTint = Color(0xFFE5E7EB),
        stripBg = Color(0xFF12151B),
        touchpadBg = Color(0xFF0B0D11),
        touchpadDot = Color(0xFF232833),
        divider = Color(0xFF272C37),
        accentSoft = Color(0xFF33141E),
        accentText = Color(0xFFFB7185),
        connectedDot = StatusGreenDark,
        toastBg = Color(0xFF1C2029),
        toastBorder = Color(0xFF313847),
        toastText = Color(0xFFF3F4F6)
    )
} else {
    RemotePalette(
        isDark = false,
        windowBg = Color(0xFFEBEEF3),
        deckBg = Color(0xFFF7F8FA),
        surface = Color(0xFFFFFFFF),
        surfacePressed = Color(0xFFE7EBF1),
        surfaceBorder = Color(0xFFD9DEE7),
        subtleBg = Color(0xFFE9EDF2),
        subtlePressed = Color(0xFFDCE1E9),
        modalBg = Color(0xFFF2F4F7),
        modalCardBg = Color(0xFFFFFFFF),
        headerIconBg = Color(0xFFFFFFFF),
        headerIconBorder = Color(0xFFD8DEE7),
        textMain = Color(0xFF111827),
        textSub = Color(0xFF525E70),
        textMuted = Color(0xFF838FA0),
        iconTint = Color(0xFF1F2937),
        stripBg = Color(0xFFE4E8EF),
        touchpadBg = Color(0xFFE6EAF0),
        touchpadDot = Color(0xFFCFD6E0),
        divider = Color(0xFFE2E6ED),
        accentSoft = Color(0xFFFAEAEE),
        accentText = Color(0xFFC81E45),
        connectedDot = StatusGreenLight,
        toastBg = Color(0xFF181C24),
        toastBorder = Color(0xFF2B313D),
        toastText = Color(0xFFF8FAFC)
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            LgRemoteApp()
        }
    }
}

@Composable
fun LgRemoteApp() {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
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

    // Alt sayfalar (Bottom Sheet)
    var showSettings by remember { mutableStateOf(false) }
    var showVoiceModal by remember { mutableStateOf(false) }
    var showKeyboardModal by remember { mutableStateOf(false) }
    var keyboardAutoTriggered by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }
    var showPhoneChList by remember { mutableStateOf(false) }
    var showPhoneApps by remember { mutableStateOf(false) }
    var showPhoneInput by remember { mutableStateOf(false) }
    var channelSearchQuery by remember { mutableStateOf("") }

    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("Örnek bir komuta dokun veya mikrofonla söyle") }
    var lastTvKeyboardState by remember { mutableStateOf(false) }

    val palette = paletteFor(isDark)

    // Sistem çubuklarını temayla uyumlu hale getir
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }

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

    fun scheduleChannelRefresh() {
        scope.launch {
            isLoadingChannel = true
            delay(650)
            refreshTvState(includeChannels = false)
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
        val cmd = rawText.lowercase(Locale.forLanguageTag("tr-TR")).trim()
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
            darkColorScheme(
                primary = LgCrimson,
                onPrimary = Color.White,
                background = palette.windowBg,
                surface = palette.surface,
                onSurface = palette.textMain
            )
        } else {
            lightColorScheme(
                primary = LgCrimson,
                onPrimary = Color.White,
                background = palette.windowBg,
                surface = palette.surface,
                onSurface = palette.textMain
            )
        }
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.windowBg
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.windowBg)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. ÜST BAR (Temaya uyumlu, sade mat donanım başlığı)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.windowBg)
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeaderIconButton(
                            palette = palette,
                            bgOverride = palette.accentSoft,
                            borderOverride = LgCrimson.copy(alpha = if (isDark) 0.35f else 0.25f),
                            isStrongHaptic = true,
                            onClick = { sendKey(LgKey.POWER, "Güç komutu gönderildi") }
                        ) {
                            PowerIcon(color = palette.accentText, size = 18.dp)
                        }

                        // TV Bağlantı Seçici Kapsülü
                        TactileBox(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = palette.headerIconBg,
                            pressedColor = palette.surfacePressed,
                            borderColor = palette.headerIconBorder,
                            onClick = { showSettings = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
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
                                                isConnecting -> if (isDark) StatusAmberBright else StatusAmber
                                                isConnected -> palette.connectedDot
                                                else -> palette.textMuted
                                            }
                                        )
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = when {
                                            isConnecting -> "Bağlanıyor..."
                                            isConnected -> "LG Smart TV"
                                            else -> "TV Bağlı Değil"
                                        },
                                        color = palette.textMain,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Hızlı Açık / Koyu Tema
                        HeaderIconButton(
                            palette = palette,
                            onClick = {
                                isDark = !isDark
                                prefs.edit().putBoolean("is_dark", isDark).apply()
                            }
                        ) {
                            ThemeIcon(isDark = isDark, color = palette.iconTint, size = 18.dp)
                        }

                        // Ayarlar
                        HeaderIconButton(
                            palette = palette,
                            onClick = { showSettings = true }
                        ) {
                            SettingsIcon(color = palette.iconTint, size = 18.dp)
                        }
                    }

                    // 2. TV YAYIN EKRANI (Her iki temada da gerçekçi koyu TV çerçevesi)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(TvFrameBg)
                            .border(1.dp, TvBezelBorder, RoundedCornerShape(20.dp))
                    ) {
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
                                    .background(Color.Black.copy(alpha = 0.22f))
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
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (cur != null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val updated = if (isFav) favChannels - cur.major else favChannels + cur.major
                                            favChannels = updated
                                            prefs.edit()
                                                .putStringSet("fav_channels", updated.map { it.toString() }.toSet())
                                                .apply()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                StarIcon(
                                    color = if (isFav) StarGold else TvTextMuted,
                                    filled = isFav,
                                    size = 16.dp
                                )
                            }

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
                                color = TvTextLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .basicMarquee()
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = cur?.chType ?: "TV",
                                    color = Color(0xFFD1D5DB),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.4.sp
                                )
                            }
                        }

                        // Orta Yayın Bilgisi veya Yükleniyor Halkası
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoadingChannel || isConnecting) {
                                CircularProgressIndicator(
                                    color = LgCrimson,
                                    trackColor = Color.White.copy(alpha = 0.12f),
                                    strokeWidth = 2.8.dp,
                                    modifier = Modifier.size(40.dp)
                                )
                            } else if (bmp == null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TvFrameIcon(
                                            color = if (isConnected) Color(0xFFFB7185) else TvTextMuted,
                                            size = 22.dp
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = if (cur != null) "KANAL ${cur.major}" else if (isConnected) "BAĞLI" else "HAZIR",
                                        color = TvTextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.sp
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = cur?.name ?: if (isConnected) "LG Smart TV" else "TV Bağlantısı Bekleniyor",
                                        color = TvTextLight,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    if (!cur?.program.isNullOrBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = cur!!.program,
                                            color = TvTextMuted,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Alt Köşeler: Sesli Komut (Sol) + Ekranı Yenile (Sağ)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TactileBox(
                                modifier = Modifier.height(36.dp),
                                shape = RoundedCornerShape(12.dp),
                                backgroundColor = TvOverlayPill.copy(alpha = 0.88f),
                                pressedColor = Color(0xFF252A34),
                                borderColor = Color.White.copy(alpha = 0.14f),
                                onClick = {
                                    voiceStatus = "Örnek bir komuta dokun veya mikrofonla söyle"
                                    showVoiceModal = true
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    MicIcon(color = Color(0xFFFB7185), size = 15.dp)
                                    Text(
                                        text = "Sesli Komut",
                                        color = TvTextLight,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            TactileBox(
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(12.dp),
                                backgroundColor = TvOverlayPill.copy(alpha = 0.88f),
                                pressedColor = Color(0xFF252A34),
                                borderColor = Color.White.copy(alpha = 0.14f),
                                onClick = {
                                    scope.launch {
                                        isLoadingChannel = true
                                        refreshTvState(includeChannels = false)
                                        isLoadingChannel = false
                                        showToast("TV ekranı yenilendi")
                                    }
                                }
                            ) {
                                CameraIcon(color = TvTextLight, size = 16.dp)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // 3. ALT KUMANDA PANELİ (One UI yüzey katmanı: Ana Kumanda veya Inline Rakamlar 0-9)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(palette.deckBg)
                            .border(1.dp, palette.surfaceBorder.copy(alpha = if (isDark) 0.55f else 0.7f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 18.dp)
                    ) {
                        AnimatedContent(
                            targetState = showNumpad,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                            },
                            label = "deck_numpad_switch"
                        ) { numpadVisible ->
                            if (!numpadVisible) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Sol: Ses + / - (Press-and-hold destekli ergonomik kapsül)
                                    VerticalRocker(
                                        palette = palette,
                                        centerText = "SES",
                                        repeatIntervalMs = 135L,
                                        topContent = { PlusIcon(color = palette.iconTint, size = 20.dp) },
                                        bottomContent = { MinusIcon(color = palette.iconTint, size = 20.dp) },
                                        onTopTrigger = { sendKey(LgKey.VOL_UP) },
                                        onBottomTrigger = { sendKey(LgKey.VOL_DOWN) }
                                    )

                                    // Orta: 2x3 Yuvarlak Tuşlar
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        // Satır 1: Smart + Rakamlar
                                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                                            CircleRemoteButton(
                                                label = "Smart",
                                                palette = palette,
                                                onClick = {
                                                    // Smart tuşu TV'de Smart menüsünü açar ve Dokunmatik Paneli otomatik getirir
                                                    sendKey(LgKey.HOME)
                                                    touchpadPage = 0
                                                    showTouchpad = true
                                                }
                                            ) {
                                                HomeIcon(color = palette.iconTint, size = 20.dp)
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
                                                Text(
                                                    text = "123",
                                                    color = palette.iconTint,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = (-0.2).sp
                                                )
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
                                                AppsGridIcon(color = palette.iconTint, size = 19.dp)
                                            }
                                            CircleRemoteButton(
                                                label = "Kanal Listesi",
                                                palette = palette,
                                                onClick = {
                                                    if (menuMode == "phone") {
                                                        channelSearchQuery = ""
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
                                                ListIcon(color = palette.iconTint, size = 19.dp)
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
                                                    KeyboardIcon(color = palette.iconTint, size = 20.dp)
                                                } else {
                                                    MuteIcon(color = palette.iconTint, size = 19.dp)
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
                                                InputIcon(color = palette.iconTint, size = 19.dp)
                                            }
                                        }
                                    }

                                    // Sağ: Kanal ▲ / ▼ (Press-and-hold destekli, bırakınca ekranı/kanalı yeniler)
                                    VerticalRocker(
                                        palette = palette,
                                        centerText = "KNL",
                                        repeatIntervalMs = 280L,
                                        topContent = { ChevronUpIcon(color = palette.iconTint, size = 22.dp) },
                                        bottomContent = { ChevronDownIcon(color = palette.iconTint, size = 22.dp) },
                                        onTopTrigger = { sendKey(LgKey.CH_UP) },
                                        onBottomTrigger = { sendKey(LgKey.CH_DOWN) },
                                        onRelease = { scheduleChannelRefresh() }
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
                        }

                        Spacer(Modifier.height(16.dp))

                        // 4. ALT DOKUNMATİK PANEL TUTAMACI
                        TactileBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = palette.surface,
                            pressedColor = palette.surfacePressed,
                            borderColor = palette.surfaceBorder,
                            onClick = {
                                touchpadPage = 0
                                showTouchpad = true
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CursorIcon(color = palette.accentText, size = 16.dp)
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = "Dokunmatik Panel",
                                    color = palette.textMain,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.width(8.dp))
                                ChevronUpIcon(color = palette.textMuted, size = 15.dp)
                            }
                        }
                    }
                }

                // 5. TAM EKRAN DOKUNMATİK FARE ↔ YÖN TUŞLARI ÇEKMECESİ (SONSUZ YATAY DÖNGÜ)
                AnimatedVisibility(
                    visible = showTouchpad,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(tween(180)),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(240, easing = FastOutSlowInEasing)
                    ) + fadeOut(tween(160))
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
                        onOpenVoice = {
                            voiceStatus = "Örnek bir komuta dokun veya mikrofonla söyle"
                            showVoiceModal = true
                        },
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

                // TELEFON MODU: KANAL LİSTESİ ALT SAYFASI
                BottomSheetOverlay(
                    visible = showPhoneChList,
                    palette = palette,
                    title = "TV Kanal Listesi",
                    subtitle = if (channelList.isNotEmpty()) "${channelList.size} kanal bulundu" else null,
                    onClose = { showPhoneChList = false }
                ) {
                    if (channelList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.modalCardBg)
                                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "TV'den kanal listesi alınamadı veya TV bağlı değil.",
                                color = palette.textSub,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = channelSearchQuery,
                            onValueChange = { channelSearchQuery = it },
                            placeholder = { Text("Kanal adı veya numara ara", color = palette.textMuted, fontSize = 13.sp) },
                            leadingIcon = { SearchIcon(color = palette.textMuted, size = 16.dp) },
                            trailingIcon = {
                                if (channelSearchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable { channelSearchQuery = "" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CloseIcon(color = palette.textSub, size = 14.dp)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = remoteTextFieldColors(palette),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        val filteredChannels = remember(channelList, channelSearchQuery, favChannels) {
                            val q = channelSearchQuery.trim().lowercase(Locale.forLanguageTag("tr-TR"))
                            val list = if (q.isEmpty()) channelList else {
                                channelList.filter {
                                    it.name.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                                        it.major.toString().contains(q)
                                }
                            }
                            list.sortedByDescending { favChannels.contains(it.major) }
                        }
                        if (filteredChannels.isEmpty()) {
                            Text(
                                text = "Aramanızla eşleşen kanal bulunamadı.",
                                color = palette.textSub,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 18.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredChannels, key = { "${it.major}_${it.minor}_${it.name}" }) { ch ->
                                    val selected = currentChannel?.major == ch.major
                                    val isFav = favChannels.contains(ch.major)
                                    TactileBox(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        backgroundColor = if (selected) LgCrimson else palette.modalCardBg,
                                        pressedColor = if (selected) LgCrimsonPressed else palette.surfacePressed,
                                        borderColor = if (selected) LgCrimson else palette.surfaceBorder,
                                        onClick = {
                                            showPhoneChList = false
                                            switchToChannel(ch)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = ch.major.toString(),
                                                color = if (selected) Color.White.copy(alpha = 0.9f) else palette.accentText,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                modifier = Modifier.width(44.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ch.name,
                                                    color = if (selected) Color.White else palette.textMain,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (ch.program.isNotBlank()) {
                                                    Text(
                                                        text = ch.program,
                                                        color = if (selected) Color.White.copy(alpha = 0.78f) else palette.textSub,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (isFav) {
                                                Spacer(Modifier.width(8.dp))
                                                StarIcon(
                                                    color = if (selected) Color.White else StarGold,
                                                    filled = true,
                                                    size = 15.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TELEFON MODU: UYGULAMALAR ALT SAYFASI
                BottomSheetOverlay(
                    visible = showPhoneApps,
                    palette = palette,
                    title = "Uygulamalar",
                    subtitle = "TV kısayollarını doğrudan açın",
                    onClose = { showPhoneApps = false }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PhoneActionTile(
                            title = "Smart Apps",
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            icon = { AppsGridIcon(color = palette.accentText, size = 20.dp) }
                        ) {
                            showPhoneApps = false
                            sendKey(LgKey.MY_APPS, "Uygulamalar açıldı")
                        }
                        PhoneActionTile(
                            title = "Smart Menü",
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            icon = { HomeIcon(color = palette.accentText, size = 20.dp) }
                        ) {
                            showPhoneApps = false
                            sendKey(LgKey.HOME, "Smart açıldı")
                            touchpadPage = 0
                            showTouchpad = true
                        }
                        PhoneActionTile(
                            title = "Hızlı Menü",
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            icon = { SlidersIcon(color = palette.accentText, size = 20.dp) }
                        ) {
                            showPhoneApps = false
                            sendKey(LgKey.QUICK_MENU, "Hızlı Menü")
                        }
                    }
                }

                // TELEFON MODU: GİRİŞ KAYNAĞI ALT SAYFASI
                BottomSheetOverlay(
                    visible = showPhoneInput,
                    palette = palette,
                    title = "Giriş Kaynağı (Input)",
                    subtitle = "TV'deki HDMI, anten ve AV kaynakları",
                    onClose = { showPhoneInput = false }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.modalCardBg)
                            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "TV ekranındaki kaynak menüsünü açıp yön tuşlarıyla veya dokunmatik panelle seçim yapabilirsiniz.",
                            color = palette.textSub,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showPhoneInput = false
                                sendKey(LgKey.INPUT, "Giriş listesi açıldı")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LgCrimson),
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            InputIcon(color = Color.White, size = 17.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "TV Kaynak Listesini Aç / Değiştir",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // KLAVYE ALT SAYFASI
                BottomSheetOverlay(
                    visible = showKeyboardModal,
                    palette = palette,
                    title = if (keyboardAutoTriggered) "TV Yazı Girişi Algılandı" else "TV Klavyesi",
                    subtitle = if (keyboardAutoTriggered) "Yazdığınız metin doğrudan TV arama alanına gönderilir" else "YouTube, tarayıcı veya arama kutusuna metin gönderin",
                    onClose = { showKeyboardModal = false }
                ) {
                    fun submitKeyboardText() {
                        val textToSend = keyboardText.trim()
                        if (textToSend.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                    }

                    if (keyboardAutoTriggered) {
                        Row(
                            modifier = Modifier
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accentSoft)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KeyboardIcon(color = palette.accentText, size = 13.dp)
                            Text(
                                text = "Otomatik algılandı",
                                color = palette.accentText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = keyboardText,
                        onValueChange = { keyboardText = it },
                        placeholder = { Text("TV'deki arama kutusuna yaz...", color = palette.textMuted, fontSize = 14.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        trailingIcon = {
                            if (keyboardText.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable { keyboardText = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    CloseIcon(color = palette.textSub, size = 14.dp)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitKeyboardText() }),
                        colors = remoteTextFieldColors(palette),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TactileBox(
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(13.dp),
                            backgroundColor = palette.subtleBg,
                            pressedColor = palette.subtlePressed,
                            borderColor = palette.surfaceBorder,
                            onClick = { keyboardText = "" }
                        ) {
                            Text(
                                text = "Temizle",
                                color = palette.textMain,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                        Button(
                            onClick = { submitKeyboardText() },
                            colors = ButtonDefaults.buttonColors(containerColor = LgCrimson),
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text(
                                text = "TV'ye Gönder",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // SESLİ KOMUT ALT SAYFASI
                BottomSheetOverlay(
                    visible = showVoiceModal,
                    palette = palette,
                    title = "Sesli Komut",
                    subtitle = voiceStatus,
                    onClose = { showVoiceModal = false }
                ) {
                    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
                    val pulseScale by pulseTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.12f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(750, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "mic_pulse_scale"
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Ortalanmış temiz mikrofon tuşu
                        Box(
                            modifier = Modifier.size(84.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isListening) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(LgCrimson.copy(alpha = 0.2f))
                                )
                            }
                            TactileBox(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                backgroundColor = if (isListening) LgCrimsonPressed else LgCrimson,
                                pressedColor = LgCrimsonPressed,
                                isStrongHaptic = true,
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startVoiceListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            ) {
                                MicIcon(color = Color.White, size = 26.dp)
                            }
                        }

                        // Hızlı komut çipleri (2 düzenli satırda tamamı görünür)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val row1 = listOf("Sesi 5 aç", "Sessiz", "Smart")
                            val row2 = listOf("Uygulamalar", "Kanal 1", "Kapat")
                            listOf(row1, row2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { cmd ->
                                        TactileBox(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            backgroundColor = palette.modalCardBg,
                                            pressedColor = palette.surfacePressed,
                                            borderColor = palette.surfaceBorder,
                                            onClick = { executeVoiceCommand(cmd) }
                                        ) {
                                            Text(
                                                text = cmd,
                                                color = palette.textMain,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // AYARLAR & BAĞLANTI ALT SAYFASI
                SettingsSheetOverlay(
                    visible = showSettings,
                    palette = palette,
                    isDark = isDark,
                    menuMode = menuMode,
                    tvIp = tvIp,
                    pinCode = pinCode,
                    mouseSpeed = mouseSpeed,
                    isConnected = isConnected,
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

                // TOAST BİLDİRİMİ
                AnimatedVisibility(
                    visible = toastMessage != null,
                    enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { -it / 2 }),
                    exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { -it / 2 }),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 62.dp, start = 24.dp, end = 24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.toastBg.copy(alpha = 0.96f))
                            .border(1.dp, palette.toastBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(LgCrimson)
                        )
                        Text(
                            text = toastMessage.orEmpty(),
                            color = palette.toastText,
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
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.windowBg)
    ) {
        // Üst Bar (Dokunmatik Panel / Yön Tuşları)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.windowBg)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TactileBox(
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(12.dp),
                backgroundColor = palette.headerIconBg,
                pressedColor = palette.surfacePressed,
                borderColor = palette.headerIconBorder,
                onClick = onClose
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChevronDownIcon(color = palette.iconTint, size = 15.dp)
                    Text(
                        text = "Kumanda",
                        color = palette.textMain,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = if (page == 0) "Dokunmatik Panel" else "Yön Tuşları",
                color = palette.textMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showKeyboardButton) {
                    HeaderIconButton(palette = palette, size = 36.dp, onClick = onOpenKeyboard) {
                        KeyboardIcon(color = palette.iconTint, size = 16.dp)
                    }
                }
                HeaderIconButton(palette = palette, size = 36.dp, onClick = onOpenSettings) {
                    SettingsIcon(color = palette.iconTint, size = 16.dp)
                }
            }
        }

        // Sağa / Sola Sonsuz Geçiş Şeridi (Kaydırarak veya dokunarak anında geçiş)
        var stripDragAccum by remember { mutableFloatStateOf(0f) }
        val dot0Width by animateDpAsState(if (page == 0) 22.dp else 7.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "dot0")
        val dot1Width by animateDpAsState(if (page == 1) 22.dp else 7.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "dot1")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.stripBg)
                .border(0.5.dp, palette.divider)
                .pointerInput(page) {
                    detectHorizontalDragGestures(
                        onDragStart = { stripDragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> stripDragAccum += dragAmount },
                        onDragEnd = {
                            if (abs(stripDragAccum) > 35f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwitchPage(if (stripDragAccum < 0f) 1 else -1)
                            }
                        }
                    )
                }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSwitchPage(-1)
                    },
                contentAlignment = Alignment.Center
            ) {
                ChevronLeftIcon(color = palette.textSub, size = 16.dp)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSwitchPage(1)
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(dot0Width)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (page == 0) LgCrimson else palette.textMuted.copy(alpha = 0.45f))
                )
                Box(
                    modifier = Modifier
                        .width(dot1Width)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (page == 1) LgCrimson else palette.textMuted.copy(alpha = 0.45f))
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSwitchPage(1)
                    },
                contentAlignment = Alignment.Center
            ) {
                ChevronRightIcon(color = palette.textSub, size = 16.dp)
            }
        }

        // Orta Alan: Dokunmatik Fare ↔ Yön Tuşları (Sonsuz Döngü Animasyonu)
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (swipeDirection >= 0) {
                    (slideInHorizontally { it } + fadeIn(tween(180))) togetherWith (slideOutHorizontally { -it } + fadeOut(tween(150)))
                } else {
                    (slideInHorizontally { -it } + fadeIn(tween(180))) togetherWith (slideOutHorizontally { it } + fadeOut(tween(150)))
                }
            },
            label = "touchpad_dpad_loop",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { currentPage ->
            if (currentPage == 0) {
                // DOKUNMATİK FARE (Sabit ortalı imleç, koordinat yazısı YOK, sağda kaydırma şeridi, kenardan kaydırınca Yön Tuşlarına geçer)
                var accumX by remember { mutableFloatStateOf(0f) }
                var accumY by remember { mutableFloatStateOf(0f) }
                var edgeSwipeActive by remember { mutableStateOf(false) }
                var edgeDragTotal by remember { mutableFloatStateOf(0f) }
                var scrollAccum by remember { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.touchpadBg)
                        .border(1.dp, palette.surfaceBorder, RoundedCornerShape(24.dp))
                        .pointerInput(mouseSpeed) {
                            detectTapGestures(onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClickMouse()
                            })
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
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSwitchPage(if (edgeDragTotal < 0f) 1 else -1)
                                    }
                                    edgeSwipeActive = false
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Çok hafif mat trackpad nokta dokusu
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 28.dp.toPx()
                        val dotRadius = 1.dp.toPx()
                        var y = step
                        while (y < size.height - step / 2f) {
                            var x = step
                            while (x < size.width - step * 1.5f) {
                                drawCircle(
                                    color = palette.touchpadDot,
                                    radius = dotRadius,
                                    center = Offset(x, y)
                                )
                                x += step
                            }
                            y += step
                        }
                    }

                    // Sabit Ortalanmış İmleç Amblemi (Parmağı takip etmez, koordinat yazısı yok)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(palette.surface.copy(alpha = if (palette.isDark) 0.55f else 0.72f))
                                .border(1.dp, palette.surfaceBorder.copy(alpha = 0.8f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            CursorIcon(color = palette.iconTint.copy(alpha = 0.88f), size = 30.dp)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Kaydır: Hareket  ·  Dokun: Tıkla",
                            color = palette.textSub.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Sağ Kenar Kaydırma Şeridi
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp)
                            .width(28.dp)
                            .height(196.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface.copy(alpha = 0.92f))
                            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(14.dp))
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { scrollAccum = 0f },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        scrollAccum += dragAmount
                                        if (abs(scrollAccum) > 36f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onScrollWheel(scrollAccum < 0f)
                                            scrollAccum = 0f
                                        }
                                    }
                                )
                            }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        ChevronUpIcon(color = palette.textMuted, size = 12.dp)
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.textMuted.copy(alpha = 0.55f))
                        )
                        ChevronDownIcon(color = palette.textMuted, size = 12.dp)
                    }
                }
            } else {
                // YÖN TUŞLARI (D-Pad + Medya — Sağa veya sola kaydırınca sonsuz döngüyle Dokunmatik Fareye döner)
                var dpadDrag by remember { mutableFloatStateOf(0f) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.touchpadBg)
                        .border(1.dp, palette.surfaceBorder, RoundedCornerShape(24.dp))
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { dpadDrag = 0f },
                                onHorizontalDrag = { _, dragAmount -> dpadDrag += dragAmount },
                                onDragEnd = {
                                    if (abs(dpadDrag) > 55f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSwitchPage(if (dpadDrag < 0f) 1 else -1)
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Dairesel One UI tarzı D-Pad tabanı
                    Box(
                        modifier = Modifier
                            .size(244.dp)
                            .clip(CircleShape)
                            .background(palette.surface.copy(alpha = if (palette.isDark) 0.35f else 0.55f))
                            .border(1.dp, palette.surfaceBorder.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DpadKeyButton(palette = palette, onClick = { onKey(LgKey.UP, null) }) {
                                ChevronUpIcon(color = palette.iconTint, size = 24.dp)
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DpadKeyButton(palette = palette, onClick = { onKey(LgKey.LEFT, null) }) {
                                    ChevronLeftIcon(color = palette.iconTint, size = 24.dp)
                                }
                                TactileBox(
                                    modifier = Modifier.size(76.dp),
                                    shape = CircleShape,
                                    backgroundColor = LgCrimson,
                                    pressedColor = LgCrimsonPressed,
                                    isStrongHaptic = true,
                                    onClick = { onKey(LgKey.OK, null) }
                                ) {
                                    Text(
                                        text = "OK",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                DpadKeyButton(palette = palette, onClick = { onKey(LgKey.RIGHT, null) }) {
                                    ChevronRightIcon(color = palette.iconTint, size = 24.dp)
                                }
                            }
                            DpadKeyButton(palette = palette, onClick = { onKey(LgKey.DOWN, null) }) {
                                ChevronDownIcon(color = palette.iconTint, size = 24.dp)
                            }
                        }
                    }

                    Spacer(Modifier.height(30.dp))

                    // Medya ve Yardımcı Tuşlar (tutarlı vektör ikonlu)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MediaActionChip("Sessiz", palette, Modifier.weight(1f), icon = { MuteIcon(palette.iconTint, 16.dp) }) {
                            onKey(LgKey.MUTE, "Sessiz")
                        }
                        MediaActionChip("Oynat", palette, Modifier.weight(1f), icon = { PlayIcon(palette.iconTint, 16.dp) }) {
                            onKey(LgKey.PLAY, null)
                        }
                        MediaActionChip("Duraklat", palette, Modifier.weight(1f), icon = { PauseIcon(palette.iconTint, 16.dp) }) {
                            onKey(LgKey.PAUSE, null)
                        }
                        MediaActionChip("Menü", palette, Modifier.weight(1f), icon = { SlidersIcon(palette.iconTint, 16.dp) }) {
                            onKey(LgKey.QUICK_MENU, null)
                        }
                    }
                }
            }
        }

        // Alt Kontrol Çubuğu: Ses - / + (Press-and-hold) | Sesli Komut | Geri
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(palette.deckBg)
                .border(1.dp, palette.surfaceBorder.copy(alpha = 0.5f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Press-and-hold yatay Ses kapsülü
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(22.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PressAndHoldZone(
                    modifier = Modifier
                        .width(44.dp)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
                    idleColor = Color.Transparent,
                    pressedColor = palette.surfacePressed,
                    repeatIntervalMs = 135L,
                    onTrigger = { onKey(LgKey.VOL_DOWN, null) }
                ) {
                    MinusIcon(color = palette.iconTint, size = 16.dp)
                }
                Text(
                    text = "SES",
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                PressAndHoldZone(
                    modifier = Modifier
                        .width(44.dp)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
                    idleColor = Color.Transparent,
                    pressedColor = palette.surfacePressed,
                    repeatIntervalMs = 135L,
                    onTrigger = { onKey(LgKey.VOL_UP, null) }
                ) {
                    PlusIcon(color = palette.iconTint, size = 16.dp)
                }
            }

            TactileBox(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                backgroundColor = palette.accentSoft,
                pressedColor = LgCrimson.copy(alpha = 0.28f),
                borderColor = LgCrimson.copy(alpha = 0.55f),
                onClick = onOpenVoice
            ) {
                MicIcon(color = palette.accentText, size = 19.dp)
            }

            TactileBox(
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(22.dp),
                backgroundColor = palette.surface,
                pressedColor = palette.surfacePressed,
                borderColor = palette.surfaceBorder,
                onClick = { onKey(LgKey.BACK, null) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    BackArrowIcon(color = palette.iconTint, size = 16.dp)
                    Text(
                        text = "Geri",
                        color = palette.textMain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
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
                    .height(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(13.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = if (numBuffer.isBlank()) "Kanal numarası girin..." else numBuffer,
                    color = if (numBuffer.isBlank()) palette.textMuted else palette.textMain,
                    fontSize = if (numBuffer.isBlank()) 13.sp else 16.sp,
                    fontWeight = if (numBuffer.isBlank()) FontWeight.Normal else FontWeight.Bold,
                    fontFamily = if (numBuffer.isBlank()) FontFamily.Default else FontFamily.Monospace
                )
            }
            TactileBox(
                modifier = Modifier
                    .width(48.dp)
                    .height(42.dp),
                shape = RoundedCornerShape(13.dp),
                backgroundColor = palette.surface,
                pressedColor = palette.surfacePressed,
                borderColor = palette.surfaceBorder,
                onClick = onBackspace
            ) {
                BackspaceIcon(color = palette.iconTint, size = 18.dp)
            }
            TactileBox(
                modifier = Modifier
                    .height(42.dp),
                shape = RoundedCornerShape(13.dp),
                backgroundColor = palette.subtleBg,
                pressedColor = palette.subtlePressed,
                borderColor = palette.surfaceBorder,
                onClick = onClose
            ) {
                Text(
                    text = "Kapat",
                    color = palette.textMain,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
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
                    TactileBox(
                        shape = RoundedCornerShape(10.dp),
                        backgroundColor = palette.surface,
                        pressedColor = palette.surfacePressed,
                        borderColor = palette.surfaceBorder,
                        onClick = { onPickChannel(ch) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(ch.major.toString(), color = palette.accentText, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text(ch.name, color = palette.textMain, fontSize = 12.sp, maxLines = 1)
                        }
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
                    TactileBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(13.dp),
                        backgroundColor = palette.surface,
                        pressedColor = palette.surfacePressed,
                        borderColor = palette.surfaceBorder,
                        onClick = { onDigit(digit) }
                    ) {
                        Text(
                            text = digit,
                            color = palette.textMain,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TactileBox(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(13.dp),
                backgroundColor = palette.subtleBg,
                pressedColor = palette.subtlePressed,
                borderColor = palette.surfaceBorder,
                onClick = { if (numBuffer.isNotEmpty()) onClear() else onQuickView() }
            ) {
                Text(
                    text = if (numBuffer.isNotEmpty()) "Temizle" else "Önceki",
                    color = palette.textMain,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            TactileBox(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(13.dp),
                backgroundColor = palette.surface,
                pressedColor = palette.surfacePressed,
                borderColor = palette.surfaceBorder,
                onClick = { onDigit("0") }
            ) {
                Text(
                    text = "0",
                    color = palette.textMain,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            TactileBox(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(13.dp),
                backgroundColor = LgCrimson,
                pressedColor = LgCrimsonPressed,
                isStrongHaptic = true,
                onClick = onOk
            ) {
                Text(
                    text = "OK",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SettingsSheetOverlay(
    visible: Boolean,
    palette: RemotePalette,
    isDark: Boolean,
    menuMode: String,
    tvIp: String,
    pinCode: String,
    mouseSpeed: Float,
    isConnected: Boolean,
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
    val haptic = LocalHapticFeedback.current

    BottomSheetOverlay(
        visible = visible,
        palette = palette,
        title = "TV Bağlantısı ve Ayarlar",
        subtitle = when {
            isConnecting -> "TV ile eşleştiriliyor..."
            isConnected && tvIp.isNotBlank() -> "Bağlı · $tvIp"
            else -> "LG NetCast 2012–2013 (ROAP/UDAP)"
        },
        onClose = onClose
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Grup 1: Görünüm ve Kullanım Modu
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.modalCardBg)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Görünüm Teması",
                        color = palette.textMain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.subtleBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SegmentBtn("Koyu Tema", isDark, palette, Modifier.weight(1f)) { onThemeChange(true) }
                        SegmentBtn("Açık Tema", !isDark, palette, Modifier.weight(1f)) { onThemeChange(false) }
                    }
                }

                HorizontalDivider(color = palette.divider, thickness = 0.8.dp)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Menü ve Klavye Modu",
                        color = palette.textMain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.subtleBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            // Grup 2: TV Bağlantısı (IP + PIN)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.modalCardBg)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "TV IP Adresi",
                        color = palette.textMain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = tvIp,
                            onValueChange = onIpChange,
                            placeholder = { Text("192.168.1.35", color = palette.textMuted, fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(13.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            colors = remoteTextFieldColors(palette),
                            modifier = Modifier.weight(1f)
                        )
                        TactileBox(
                            modifier = Modifier
                                .height(54.dp)
                                .width(54.dp),
                            shape = RoundedCornerShape(13.dp),
                            backgroundColor = palette.subtleBg,
                            pressedColor = palette.subtlePressed,
                            borderColor = palette.surfaceBorder,
                            onClick = onDiscover
                        ) {
                            RefreshIcon(color = palette.iconTint, size = 19.dp)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "6 Haneli Şifre",
                            color = palette.textMain,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Otomatik kaydedilir",
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = onPinChange,
                        placeholder = { Text("482910", color = palette.textMuted, fontSize = 14.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onConnect() }),
                        colors = remoteTextFieldColors(palette),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Grup 3: Dokunmatik Hassasiyet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.modalCardBg)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mouse Hızı",
                        color = palette.textMain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.accentSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1fx", mouseSpeed),
                            color = palette.accentText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                Slider(
                    value = mouseSpeed,
                    onValueChange = onSpeedChange,
                    valueRange = 0.6f..3.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = LgCrimson,
                        activeTrackColor = LgCrimson,
                        inactiveTrackColor = palette.subtleBg
                    )
                )
            }

            // Alt Aksiyon Satırı: Kod İste + Bağlan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = palette.modalCardBg,
                    pressedColor = palette.surfacePressed,
                    borderColor = palette.surfaceBorder,
                    onClick = onRequestCode
                ) {
                    Text(
                        text = "Kod İste",
                        color = palette.textMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConnect()
                    },
                    enabled = !isConnecting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LgCrimson,
                        disabledContainerColor = LgCrimson.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Bağlanıyor", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Bağlan", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomSheetOverlay(
    visible: Boolean,
    palette: RemotePalette,
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        ),
                        exit = slideOutVertically(
                            targetOffsetY = { it / 2 },
                            animationSpec = tween(180, easing = FastOutSlowInEasing)
                        )
                    )
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(palette.modalBg)
                    .border(
                        width = 1.dp,
                        color = palette.surfaceBorder,
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = false
                    ) {}
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Tutamaç çizgisi
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.textMuted.copy(alpha = 0.35f))
                )
                Spacer(Modifier.height(14.dp))

                // Başlık satırı
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = palette.textMain,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                color = palette.textSub,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    TactileBox(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        backgroundColor = palette.subtleBg,
                        pressedColor = palette.subtlePressed,
                        onClick = onClose
                    ) {
                        CloseIcon(color = palette.textSub, size = 14.dp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                content()
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun VerticalRocker(
    palette: RemotePalette,
    centerText: String,
    repeatIntervalMs: Long = 150L,
    topContent: @Composable () -> Unit,
    bottomContent: @Composable () -> Unit,
    onTopTrigger: () -> Unit,
    onBottomTrigger: () -> Unit,
    onRelease: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .width(70.dp)
            .height(224.dp)
            .clip(RoundedCornerShape(35.dp))
            .background(palette.surface)
            .border(1.dp, palette.surfaceBorder, RoundedCornerShape(35.dp)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PressAndHoldZone(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 35.dp, topEnd = 35.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
            idleColor = Color.Transparent,
            pressedColor = palette.accentSoft,
            repeatIntervalMs = repeatIntervalMs,
            onTrigger = onTopTrigger,
            onRelease = onRelease
        ) {
            Box(
                modifier = Modifier.padding(top = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                topContent()
            }
        }

        // Merkez etiket + zarif ayırıcı çizgiler
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(palette.divider)
            )
            Text(
                text = centerText,
                color = palette.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(palette.divider)
            )
        }

        PressAndHoldZone(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 35.dp, bottomEnd = 35.dp),
            idleColor = Color.Transparent,
            pressedColor = palette.accentSoft,
            repeatIntervalMs = repeatIntervalMs,
            onTrigger = onBottomTrigger,
            onRelease = onRelease
        ) {
            Box(
                modifier = Modifier.padding(bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                bottomContent()
            }
        }
    }
}

/**
 * Tek dokunuşta anında komut gönderir; basılı tutulduğunda (initialDelayMs sonrası)
 * seri komut ve hafif titreşim üretir. Parmak bırakıldığında onRelease çağrılır.
 */
@Composable
private fun PressAndHoldZone(
    modifier: Modifier = Modifier,
    shape: Shape,
    idleColor: Color,
    pressedColor: Color,
    initialDelayMs: Long = 420L,
    repeatIntervalMs: Long = 140L,
    onTrigger: () -> Unit,
    onRelease: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentTrigger by rememberUpdatedState(onTrigger)
    val currentRelease by rememberUpdatedState(onRelease)
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "hold_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isPressed) pressedColor else idleColor,
        animationSpec = tween(durationMillis = if (isPressed) 60 else 150),
        label = "hold_bg"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .pointerInput(initialDelayMs, repeatIntervalMs) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentTrigger()

                    val repeatJob = scope.launch {
                        delay(initialDelayMs)
                        while (true) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentTrigger()
                            delay(repeatIntervalMs)
                        }
                    }

                    try {
                        waitForUpOrCancellation()
                    } finally {
                        repeatJob.cancel()
                        isPressed = false
                        currentRelease?.invoke()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.scale(scale)) {
            content()
        }
    }
}

/**
 * Tüm kumanda tuşlarında tutarlı scale/alpha animasyonu ve titreşim geri bildirimi sağlar.
 */
@Composable
private fun TactileBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    backgroundColor: Color,
    pressedColor: Color = backgroundColor,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    isStrongHaptic: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "tactile_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = tween(durationMillis = if (pressed) 50 else 120),
        label = "tactile_alpha"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed) pressedColor else backgroundColor,
        animationSpec = tween(durationMillis = if (pressed) 50 else 140),
        label = "tactile_bg"
    )

    val borderedModifier = if (borderColor != null) {
        modifier
            .scale(scale)
            .clip(shape)
            .background(bgColor)
            .border(borderWidth, borderColor, shape)
    } else {
        modifier
            .scale(scale)
            .clip(shape)
            .background(bgColor)
    }

    Box(
        modifier = borderedModifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(
                        if (isStrongHaptic) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                    )
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.alpha(contentAlpha)) {
            content()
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
        TactileBox(
            modifier = Modifier.size(54.dp),
            shape = CircleShape,
            backgroundColor = palette.surface,
            pressedColor = palette.surfacePressed,
            borderColor = palette.surfaceBorder,
            onClick = onClick
        ) {
            icon()
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = palette.textSub,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun DpadKeyButton(
    palette: RemotePalette,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    TactileBox(
        modifier = Modifier.size(66.dp),
        shape = CircleShape,
        backgroundColor = palette.surface,
        pressedColor = palette.surfacePressed,
        borderColor = palette.surfaceBorder,
        onClick = onClick,
        content = content
    )
}

@Composable
private fun MediaActionChip(
    text: String,
    palette: RemotePalette,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    TactileBox(
        modifier = modifier.height(58.dp),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = palette.surface,
        pressedColor = palette.surfacePressed,
        borderColor = palette.surfaceBorder,
        onClick = onClick
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            icon()
            Text(
                text = text,
                color = palette.textSub,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PhoneActionTile(
    title: String,
    palette: RemotePalette,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    TactileBox(
        modifier = modifier.height(82.dp),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = palette.modalCardBg,
        pressedColor = palette.surfacePressed,
        borderColor = palette.surfaceBorder,
        onClick = onClick
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            icon()
            Text(
                text = title,
                color = palette.textMain,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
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
    TactileBox(
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(9.dp),
        backgroundColor = if (selected) LgCrimson else Color.Transparent,
        pressedColor = if (selected) LgCrimsonPressed else palette.subtlePressed,
        onClick = onClick
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else palette.textSub,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun HeaderIconButton(
    palette: RemotePalette,
    size: Dp = 40.dp,
    bgOverride: Color? = null,
    borderOverride: Color? = null,
    isStrongHaptic: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    TactileBox(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        backgroundColor = bgOverride ?: palette.headerIconBg,
        pressedColor = palette.surfacePressed,
        borderColor = borderOverride ?: palette.headerIconBorder,
        isStrongHaptic = isStrongHaptic,
        onClick = onClick,
        content = content
    )
}

@Composable
private fun remoteTextFieldColors(palette: RemotePalette) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = palette.textMain,
    unfocusedTextColor = palette.textMain,
    focusedBorderColor = LgCrimson,
    unfocusedBorderColor = palette.surfaceBorder,
    focusedContainerColor = palette.surface,
    unfocusedContainerColor = palette.surface,
    cursorColor = LgCrimson
)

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

// ---------- TUTARLI KALINLIKTA VEKTÖR İKONLAR (Ek Gradle bağımlılığı gerektirmez) ----------

private const val ICON_STROKE_RATIO = 0.095f

@Composable
private fun PowerIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
        val inset = sw * 1.4f
        drawArc(
            color = color,
            startAngle = -52f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = Offset(inset, inset * 1.15f),
            size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        drawLine(
            color = color,
            start = Offset(this.size.width / 2f, inset * 0.55f),
            end = Offset(this.size.width / 2f, this.size.height * 0.46f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ThemeIcon(isDark: Boolean, color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
        val r = this.size.minDimension * 0.34f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        if (isDark) {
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
            drawCircle(color = color, radius = r * 0.68f, center = Offset(cx, cy), style = Stroke(width = sw))
            val ray1 = r * 1.05f
            val ray2 = r * 1.38f
            for (angle in listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)) {
                val rad = Math.toRadians(angle)
                drawLine(
                    color = color,
                    start = Offset(cx + (ray1 * cos(rad)).toFloat(), cy + (ray1 * sin(rad)).toFloat()),
                    end = Offset(cx + (ray2 * cos(rad)).toFloat(), cy + (ray2 * sin(rad)).toFloat()),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun SettingsIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.42f
        val innerR = this.size.minDimension * 0.28f
        drawCircle(color = color, radius = this.size.minDimension * 0.14f, center = Offset(cx, cy), style = Stroke(width = sw))
        val path = Path()
        val teeth = 6
        for (i in 0 until teeth * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = Math.toRadians((i * 360.0 / (teeth * 2)) - 90.0)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color, style = Stroke(width = sw, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }
}

@Composable
private fun HomeIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
        val w = this.size.width
        val h = this.size.height
        val roof = Path().apply {
            moveTo(w * 0.14f, h * 0.48f)
            lineTo(w * 0.5f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.48f)
        }
        drawPath(roof, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.44f)
            lineTo(w * 0.24f, h * 0.84f)
            lineTo(w * 0.76f, h * 0.84f)
            lineTo(w * 0.76f, h * 0.44f)
        }
        drawPath(body, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(color, Offset(w * 0.5f, h * 0.84f), Offset(w * 0.5f, h * 0.62f), sw, StrokeCap.Round)
    }
}

@Composable
private fun TvFrameIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.085f
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.1f, h * 0.18f),
            size = Size(w * 0.8f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            style = Stroke(width = sw)
        )
        drawLine(color, Offset(w * 0.34f, h * 0.84f), Offset(w * 0.66f, h * 0.84f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.72f), Offset(w * 0.5f, h * 0.84f), sw, StrokeCap.Round)
    }
}

@Composable
private fun PlusIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.105f
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.2f), Offset(w * 0.5f, h * 0.8f), sw, StrokeCap.Round)
    }
}

@Composable
private fun MinusIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.105f
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), sw, StrokeCap.Round)
    }
}

@Composable
private fun ChevronUpIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.105f
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.22f, h * 0.64f)
            lineTo(w * 0.5f, h * 0.34f)
            lineTo(w * 0.78f, h * 0.64f)
        }
        drawPath(p, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun ChevronDownIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.105f
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.22f, h * 0.36f)
            lineTo(w * 0.5f, h * 0.66f)
            lineTo(w * 0.78f, h * 0.36f)
        }
        drawPath(p, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun ChevronLeftIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.105f
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.64f, h * 0.22f)
            lineTo(w * 0.34f, h * 0.5f)
            lineTo(w * 0.64f, h * 0.78f)
        }
        drawPath(p, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun ChevronRightIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.105f
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.36f, h * 0.22f)
            lineTo(w * 0.66f, h * 0.5f)
            lineTo(w * 0.36f, h * 0.78f)
        }
        drawPath(p, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun CloseIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.12f
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), sw, StrokeCap.Round)
    }
}

@Composable
private fun RefreshIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
        val inset = sw * 1.6f
        val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
        drawArc(
            color = color,
            startAngle = 35f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        val tipX = this.size.width * 0.80f
        val tipY = this.size.height * 0.32f
        drawLine(color, Offset(tipX, tipY - this.size.height * 0.16f), Offset(tipX, tipY + this.size.height * 0.02f), sw, StrokeCap.Round)
        drawLine(color, Offset(tipX - this.size.width * 0.17f, tipY + this.size.height * 0.02f), Offset(tipX, tipY + this.size.height * 0.02f), sw, StrokeCap.Round)
    }
}

@Composable
private fun SearchIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.105f
        val r = this.size.minDimension * 0.28f
        val cx = this.size.width * 0.43f
        val cy = this.size.height * 0.43f
        drawCircle(color = color, radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
        drawLine(
            color = color,
            start = Offset(cx + r * 0.72f, cy + r * 0.72f),
            end = Offset(this.size.width * 0.86f, this.size.height * 0.86f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun StarIcon(color: Color, filled: Boolean, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.095f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.44f
        val innerR = outerR * 0.44f
        val path = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = Math.toRadians(i * 36.0 - 90.0)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            color = color,
            style = if (filled) Fill else Stroke(width = sw, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun PlayIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.10f
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.28f, h * 0.18f)
            lineTo(w * 0.80f, h * 0.5f)
            lineTo(w * 0.28f, h * 0.82f)
            close()
        }
        drawPath(p, color = color, style = Stroke(width = sw, join = StrokeJoin.Round))
    }
}

@Composable
private fun PauseIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.12f
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.34f, h * 0.2f), Offset(w * 0.34f, h * 0.8f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.66f, h * 0.2f), Offset(w * 0.66f, h * 0.8f), sw, StrokeCap.Round)
    }
}

@Composable
private fun SlidersIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.10f
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.16f, h * 0.5f), Offset(w * 0.84f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.84f, h * 0.72f), sw, StrokeCap.Round)
        drawCircle(color, sw * 1.15f, Offset(w * 0.36f, h * 0.28f))
        drawCircle(color, sw * 1.15f, Offset(w * 0.64f, h * 0.5f))
        drawCircle(color, sw * 1.15f, Offset(w * 0.42f, h * 0.72f))
    }
}

@Composable
private fun BackspaceIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.095f
        val w = this.size.width
        val h = this.size.height
        val shape = Path().apply {
            moveTo(w * 0.34f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.76f)
            lineTo(w * 0.34f, h * 0.76f)
            lineTo(w * 0.12f, h * 0.5f)
            close()
        }
        drawPath(shape, color = color, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(color, Offset(w * 0.48f, h * 0.40f), Offset(w * 0.68f, h * 0.60f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.68f, h * 0.40f), Offset(w * 0.48f, h * 0.60f), sw, StrokeCap.Round)
    }
}

@Composable
private fun MicIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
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
        val sw = size.toPx() * ICON_STROKE_RATIO
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.1f, h * 0.26f),
            size = Size(w * 0.8f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = sw)
        )
        drawCircle(color = color, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.54f), style = Stroke(width = sw))
        drawLine(color, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.64f, h * 0.24f), sw, StrokeCap.Round)
    }
}

@Composable
private fun AppsGridIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
        val box = this.size.width * 0.32f
        val gap = this.size.width * 0.14f
        val start = (this.size.width - (box * 2 + gap)) / 2f
        val r = CornerRadius(box * 0.28f, box * 0.28f)
        val offsets = listOf(
            Offset(start, start),
            Offset(start + box + gap, start),
            Offset(start, start + box + gap),
            Offset(start + box + gap, start + box + gap)
        )
        offsets.forEach { o ->
            drawRoundRect(color, o, Size(box, box), r, style = Stroke(width = sw))
        }
    }
}

@Composable
private fun ListIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
        val w = this.size.width
        val h = this.size.height
        for (y in listOf(0.26f, 0.5f, 0.74f)) {
            drawCircle(color = color, radius = sw * 0.65f, center = Offset(w * 0.18f, h * y))
            drawLine(color, Offset(w * 0.36f, h * y), Offset(w * 0.86f, h * y), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun MuteIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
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
        drawLine(color, Offset(w * 0.68f, h * 0.36f), Offset(w * 0.88f, h * 0.64f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.88f, h * 0.36f), Offset(w * 0.68f, h * 0.64f), sw, StrokeCap.Round)
    }
}

@Composable
private fun KeyboardIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * ICON_STROKE_RATIO
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.08f, h * 0.22f),
            size = Size(w * 0.84f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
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
        val sw = size.toPx() * ICON_STROKE_RATIO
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
            moveTo(w * 0.22f, h * 0.12f)
            lineTo(w * 0.82f, h * 0.52f)
            lineTo(w * 0.52f, h * 0.58f)
            lineTo(w * 0.40f, h * 0.88f)
            close()
        }
        drawPath(p, color = color)
    }
}

@Composable
private fun BackArrowIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = size.toPx() * 0.11f
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.82f, h * 0.5f), Offset(w * 0.2f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.46f, h * 0.24f), Offset(w * 0.2f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.46f, h * 0.76f), Offset(w * 0.2f, h * 0.5f), sw, StrokeCap.Round)
    }
}
