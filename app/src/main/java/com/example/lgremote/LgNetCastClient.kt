package com.example.lgremote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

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
    QUICK_MENU(405),
    MY_APPS(417)
}

data class RoapResult(
    val success: Boolean,
    val httpCode: Int = 0,
    val message: String = ""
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

    suspend fun requestPairingKey(): RoapResult {
        val xml = """<?xml version="1.0" encoding="utf-8"?><auth><type>AuthKeyReq</type></auth>"""
        return postXml("/roap/api/auth", xml, allowAutoReconnect = false)
    }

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

    suspend fun sendKey(key: LgKey): RoapResult {
        val xml = """<?xml version="1.0" encoding="utf-8"?><command><name>HandleKeyInput</name><value>${key.code}</value></command>"""
        return postXml("/roap/api/command", xml)
    }

    suspend fun moveMouse(dx: Int, dy: Int): RoapResult {
        val xml = """<?xml version="1.0" encoding="utf-8"?><command><name>HandleTouchMove</name><x>$dx</x><y>$dy</y></command>"""
        return postXml("/roap/api/command", xml)
    }

    suspend fun clickMouse(): RoapResult {
        val xml = """<?xml version="1.0" encoding="utf-8"?><command><name>HandleTouchClick</name></command>"""
        return postXml("/roap/api/command", xml)
    }

    suspend fun sendText(text: String): RoapResult {
        val safeText = escapeXml(text)
        val xml = """<?xml version="1.0" encoding="utf-8"?><event><name>TextEdited</name><state>EditEnd</state><value>$safeText</value></event>"""
        return postXml("/roap/api/event", xml)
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
}
