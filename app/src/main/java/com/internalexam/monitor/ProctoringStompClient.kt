package com.internalexam.monitor

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.Closeable
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Minimal STOMP 1.2 client over OkHttp WebSocket for realtime exam proctoring streams.
 */
class ProctoringStompClient(
    private val wsUrl: String,
    private val authHeader: String,
    private val destination: String,
    private val onConnected: () -> Unit = {},
    private val onMessagePayload: (String) -> Unit,
    private val onDisconnected: (String?) -> Unit = {}
) : Closeable {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val closed = AtomicBoolean(false)
    private var webSocket: WebSocket? = null

    fun connect() {
        val request = Request.Builder()
            .url(wsUrl)
            .addHeader("Authorization", authHeader)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val connectFrame = buildString {
                    append("CONNECT\n")
                    append("accept-version:1.2\n")
                    append("host:localhost\n")
                    append("heart-beat:10000,10000\n")
                    append("Authorization:").append(authHeader).append('\n')
                    append('\n')
                    append('\u0000')
                }
                webSocket.send(connectFrame)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (closed.get()) return
                val frames = text.split('\u0000').filter { it.isNotBlank() }
                for (rawFrame in frames) {
                    val frame = rawFrame.trimStart('\r', '\n')
                    val lines = frame.lines()
                    val command = lines.firstOrNull()?.trim().orEmpty()
                    when (command) {
                        "CONNECTED" -> {
                            val subFrame = buildString {
                                append("SUBSCRIBE\n")
                                append("id:sub-0\n")
                                append("destination:").append(destination).append('\n')
                                append('\n')
                                append('\u0000')
                            }
                            webSocket.send(subFrame)
                            onConnected()
                        }
                        "MESSAGE" -> {
                            val separatorIdx = frame.indexOf("\n\n").let { idx ->
                                if (idx >= 0) idx + 2 else frame.indexOf("\r\n\r\n").takeIf { it >= 0 }?.plus(4) ?: -1
                            }
                            if (separatorIdx in 0..frame.length) {
                                val body = frame.substring(separatorIdx).trim()
                                if (body.isNotEmpty()) {
                                    onMessagePayload(body)
                                }
                            }
                        }
                        "ERROR" -> {
                            onDisconnected(frame)
                        }
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!closed.get()) {
                    onDisconnected(t.localizedMessage ?: response?.message)
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (!closed.get()) {
                    onDisconnected(reason.ifBlank { null })
                }
            }
        })
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            runCatching {
                webSocket?.send("DISCONNECT\n\n\u0000")
                webSocket?.close(1000, "Client closed")
            }
            webSocket = null
        }
    }

    companion object {
        fun buildWsUrl(httpBaseUrl: String): String {
            val normalized = httpBaseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
            val wsBase = when {
                normalized.startsWith("https://") -> "wss://" + normalized.removePrefix("https://")
                normalized.startsWith("http://") -> "ws://" + normalized.removePrefix("http://")
                else -> "ws://$normalized"
            }
            return "${wsBase}ws-proctoring"
        }
    }
}
