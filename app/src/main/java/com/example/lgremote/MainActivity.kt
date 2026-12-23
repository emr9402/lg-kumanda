package com.example.lgremote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

/**
 * LG NetCast (2012-2013) ROAP/UDAP protokolü (Port 8080) istemcisi.
 * Saf Java/Kotlin ağ sınıfları kullanır (Google Play Services gerektirmez);
 * Android 8 - Android 17 (Samsung One UI 9, Huawei EMUI/HarmonyOS vb.) cihazların tamamında çalışır.
 */
enum class LgKey(val code: Int) {
    POWER(1),
    NUM_0(2), NUM_1(3), NUM_2(4), NUM_3(5), NUM_4(6),
    NUM_5(7), NUM_6(8), NUM_7(9), NUM_8(10), NUM_9(11),
    UP(12),
    DOWN(13),
    LEFT(14),
    RIGHT(15),
    OK(20),
    HOME(21),
    BACK(23),
    VOL_UP(24),
    VOL_DOWN(25),
    MUTE(26),
    CH_UP(27),
    CH_DOWN(28),
    PLAY(33),
    PAUSE(34),
    STOP(35),
    FAST_FORWARD(36),
    REWIND(37),
    INPUT(47),
    CH_LIST(50),
    DASH(402),
    PREV_CH(403),
    QUICK_MENU(405),
    MY_APPS(417);

    companion object {
        fun forDigit(c: Char): LgKey? = when (c) {
            '0' -> NUM_0
            '1' -> NUM_1
            '2' -> NUM_2
            '3' -> NUM_3
            '4' -> NUM_4
            '5' -> NUM_5
            '6' -> NUM_6
            '7' -> NUM_7
            '8' -> NUM_8
            '9' -> NUM_9
            else -> null
        }
    }
}

data class RoapResult(
    val success: Boolean,
    val httpCode: Int = 0,
    val message: String = ""
)

data class TvChannel(
    val major: Int,
    val minor: Int = 0,
    val name: String,
    val program: String = "",
    val sourceIndex: Int = 0,
    val physicalNum: Int = 0,
    val chType: String = "DTV"
)

class LgNetCastClient(
    var tvIp: String = "",
    var savedPin: String = "",
    private val port: Int = 8080
) {
    var sessionId: String? = null
        private set

    val isPaired: Boolean
        get() = !sessionId.isNullOrBlank()

    /**
     * Yerel ağda SSDP (UPnP) yayını ile LG TV'nin IP adresini arar.
     */
    suspend fun discoverTvIp(timeoutMs: Int = 3000): String? = withContext(Dispatchers.IO) {
        val searchPayload = buildString {
            append("M-SEARCH * HTTP/1.1\r\n")
            append("HOST: 239.255.255.250:1900\r\n")
            append("MAN: \"ssdp:discover\"\r\n")
            append("MX: 2\r\n")
            append("ST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n")
            append("\r\n")
        }.toByteArray(Charsets.UTF_8)

        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                soTimeout = timeoutMs
            }
            val group = InetAddress.getByName("239.255.255.250")
            val packet = DatagramPacket(searchPayload, searchPayload.size, group, 1900)
            socket.send(packet)

            val buffer = ByteArray(2048)
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                val response = DatagramPacket(buffer, buffer.size)
                socket.receive(response)
                val text = String(response.data, 0, response.length, Charsets.UTF_8)
                if (text.contains("LG", ignoreCase = true) ||
                    text.contains("NetCast", ignoreCase = true) ||
                    text.contains(":8080")
                ) {
                    return@withContext response.address.hostAddress
                }
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            socket?.close()
        }
    }

    /**
     * 1. Adım: TV ekranında 6 haneli eşleştirme şifresinin çıkmasını ister.
     */
    suspend fun requestPairingKey(): RoapResult {
        val xml = """<?xml version="1.0" encoding="utf-8"?><auth><type>AuthKeyReq</type></auth>"""
        return postXml("/roap/api/auth", xml, allowAutoReconnect = false)
    }

    /**
     * 2. Adım: Ekranda görünen 6 haneli şifre ile oturum açar.
     */
    suspend fun pairWithPin(pin: String): RoapResult {
        val cleanPin = pin.trim()
        savedPin = cleanPin
        val xml = """<?xml version="1.0" encoding="utf-8"?><auth><type>AuthReq</type><value>${escapeXml(cleanPin)}</value></auth>"""
        val result = postXml("/roap/api/auth", xml, allowAutoReconnect = false)
        if (result.success) {
            val extracted = Regex("<session>(.*?)</session>").find(result.message)?.groupValues?.getOrNull(1)
            sessionId = extracted ?: "paired"
        }
        return result
    }

    /**
     * Standart kumanda tuşu gönderir (Ses, Kanal, Yön, OK, Geri, Home, Input, Kanal Listesi, Smart vb.).
     */
    suspend fun sendKey(key: LgKey): RoapResult {
        val xml = """<?xml version="1.0" encoding="utf-8"?><command><name>HandleKeyInput</name><value>${key.code}</value></command>"""
        return postXml("/roap/api/command", xml)
    }

    /**
     * Rakam tuşlarını sırayla gönderip kanala geçer.
     */
    suspend fun sendChannelDigits(digits: String): RoapResult {
        var lastResult = RoapResult(false, 0, "Geçersiz kanal")
        for (ch in digits.trim()) {
            val key = LgKey.forDigit(ch) ?: continue
            lastResult = sendKey(key)
            if (!lastResult.success) return lastResult
            delay(140)
        }
        delay(120)
        return sendKey(LgKey.OK)
    }

    /**
     * TV'den çekilen kanal nesnesiyle doğrudan kanala geçer (desteklenmezse rakam tuşlarına düşer).
     */
    suspend fun changeChannel(channel: TvChannel): RoapResult {
        val xml = buildString {
            append("""<?xml version="1.0" encoding="utf-8"?>""")
            append("<command>")
            append("<name>HandleChannelChange</name>")
            append("<major>${channel.major}</major>")
            append("<minor>${channel.minor}</minor>")
            append("<sourceIndex>${channel.sourceIndex}</sourceIndex>")
            append("<physicalNum>${channel.physicalNum}</physicalNum>")
            append("</command>")
        }
        val res = postXml("/roap/api/command", xml)
        return if (res.success) res else sendChannelDigits(channel.major.toString())
    }

    /**
     * TV ekranındaki mouse imlecini (dx, dy) kadar hareket ettirir.
     */
    suspend fun moveMouse(dx: Int, dy: Int): RoapResult {
        val xml = """<?xml version="1.0" encoding="utf-8"?><command><name>HandleTouchMove</name><x>$dx</x><y>$dy</y></command>"""
        return postXml("/roap/api/command", xml)
    }

    /**
     * TV ekranındaki mouse imlecinin bulunduğu yere tıklar.
     */
    suspend fun clickMouse(): RoapResult {
        val xml = """<?xml version="1.0" encoding="utf-8"?><command><name>HandleTouchClick</name></command>"""
        return postXml("/roap/api/command", xml)
    }

    /**
     * Sayfa kaydırma (dokunmatik panel sağ kaydırma şeridi için).
     */
    suspend fun scrollWheel(up: Boolean): RoapResult {
        val dir = if (up) "up" else "down"
        val xml = """<?xml version="1.0" encoding="utf-8"?><command><name>HandleTouchWheel</name><value>$dir</value></command>"""
        val res = postXml("/roap/api/command", xml)
        return if (res.success) res else sendKey(if (up) LgKey.UP else LgKey.DOWN)
    }

    /**
     * TV'de açık olan metin alanına (YouTube arama, tarayıcı vb.) yazı gönderir.
     */
    suspend fun sendText(text: String): RoapResult {
        val safeText = escapeXml(text)
        val xml = """<?xml version="1.0" encoding="utf-8"?><event><name>TextEdited</name><state>EditEnd</state><value>$safeText</value></event>"""
        return postXml("/roap/api/event", xml)
    }

    /**
     * TV'nin o anki ekran görüntüsünü JPEG bayt dizisi olarak çeker.
     * Not: LG, HDMI veya YouTube gibi telif korumalı ekranlarda siyah kare döndürebilir.
     */
    suspend fun fetchScreenImage(): ByteArray? = withContext(Dispatchers.IO) {
        if (tvIp.isBlank() || !isPaired) return@withContext null
        val bytes = getBytesWithReauth("/roap/api/data?target=screen_image")
            ?: getBytesWithReauth("/udap/api/data?target=screen_image")
        if (bytes != null && bytes.size > 512) bytes else null
    }

    /**
     * TV'de o an açık olan kanal ve program bilgisini çeker.
     */
    suspend fun fetchCurrentChannel(): TvChannel? = withContext(Dispatchers.IO) {
        if (tvIp.isBlank() || !isPaired) return@withContext null
        val xml = getTextWithReauth("/roap/api/data?target=cur_channel")
            ?: getTextWithReauth("/udap/api/data?target=cur_channel")
            ?: return@withContext null
        parseChannelBlock(xml)
    }

    /**
     * TV'deki gerçek kanal listesini (numara + isim) çeker.
     */
    suspend fun fetchChannelList(): List<TvChannel> = withContext(Dispatchers.IO) {
        if (tvIp.isBlank() || !isPaired) return@withContext emptyList()
        val xml = getTextWithReauth("/roap/api/data?target=channel_list")
            ?: getTextWithReauth("/udap/api/data?target=channel_list")
            ?: return@withContext emptyList()
        val blocks = Regex("<data>(.*?)</data>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .mapNotNull { parseChannelBlock(it.groupValues[1]) }
            .distinctBy { it.major }
            .sortedBy { it.major }
            .toList()
        blocks
    }

    /**
     * TV'de o an klavye / yazı yazma ekranının açık olup olmadığını kontrol eder.
     */
    suspend fun isKeyboardActive(): Boolean = withContext(Dispatchers.IO) {
        if (tvIp.isBlank() || !isPaired) return@withContext false
        val xml = getTextWithReauth("/roap/api/data?target=context_ui")
            ?: getTextWithReauth("/udap/api/data?target=context_ui")
            ?: return@withContext false
        val mode = extractTag(xml, "mode").lowercase()
        mode.contains("keyboard") || mode.contains("text") || mode.contains("edit")
    }

    private fun parseChannelBlock(block: String): TvChannel? {
        val major = extractTag(block, "major").toIntOrNull() ?: return null
        val minor = extractTag(block, "minor").toIntOrNull() ?: 0
        val name = unescapeXml(extractTag(block, "chname").ifBlank { "Kanal $major" })
        val program = unescapeXml(extractTag(block, "progName"))
        val sourceIndex = extractTag(block, "sourceIndex").toIntOrNull() ?: 0
        val physicalNum = extractTag(block, "physicalNum").toIntOrNull() ?: 0
        val chType = extractTag(block, "chtype").ifBlank { "DTV" }.uppercase()
        return TvChannel(major, minor, name, program, sourceIndex, physicalNum, chType)
    }

    private fun extractTag(xml: String, tag: String): String {
        val match = Regex("<$tag>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL).find(xml)
        return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private suspend fun getTextWithReauth(endpoint: String): String? {
        val bytes = getBytesWithReauth(endpoint) ?: return null
        return String(bytes, Charsets.UTF_8)
    }

    private suspend fun getBytesWithReauth(endpoint: String): ByteArray? {
        val first = executeGet(endpoint)
        if (first.first in 200..299) return first.second
        if (first.first == 401 && savedPin.length == 6) {
            val reAuth = pairWithPin(savedPin)
            if (reAuth.success) {
                val second = executeGet(endpoint)
                if (second.first in 200..299) return second.second
            }
        }
        return null
    }

    private fun executeGet(endpoint: String): Pair<Int, ByteArray?> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("http://${tvIp.trim()}:$port$endpoint")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 2500
                readTimeout = 3500
            }
            val code = connection.responseCode
            val bytes = if (code in 200..299) connection.inputStream.use { it.readBytes() } else null
            code to bytes
        } catch (_: Exception) {
            0 to null
        } finally {
            connection?.disconnect()
        }
    }

    private suspend fun postXml(
        endpoint: String,
        xmlBody: String,
        allowAutoReconnect: Boolean = true
    ): RoapResult = withContext(Dispatchers.IO) {
        if (tvIp.isBlank()) {
            return@withContext RoapResult(false, 0, "Önce TV IP adresini girin.")
        }

        val firstAttempt = executePost(endpoint, xmlBody)
        if (!firstAttempt.success && firstAttempt.httpCode == 401 && allowAutoReconnect && savedPin.length == 6) {
            val reAuth = pairWithPin(savedPin)
            if (reAuth.success) {
                return@withContext executePost(endpoint, xmlBody)
            }
        }
        firstAttempt
    }

    private fun executePost(endpoint: String, xmlBody: String): RoapResult {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("http://${tvIp.trim()}:$port$endpoint")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 3000
                readTimeout = 3000
                doOutput = true
                setRequestProperty("Content-Type", "application/atom+xml; charset=utf-8")
            }

            val bytes = xmlBody.toByteArray(Charsets.UTF_8)
            connection.outputStream.use { it.write(bytes) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            RoapResult(
                success = code in 200..299,
                httpCode = code,
                message = body.ifBlank { "HTTP $code" }
            )
        } catch (e: Exception) {
            RoapResult(false, 0, e.localizedMessage ?: "Bağlantı hatası")
        } finally {
            connection?.disconnect()
        }
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun unescapeXml(input: String): String = input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
}
