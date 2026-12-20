package com.example.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalServerStatus(
    val running: Boolean = false,
    val port: Int = 4096,
    val localIp: String = "127.0.0.1",
    val requestCount: Int = 0,
    val logs: List<String> = emptyList(),
    val error: String? = null
)

class LocalStatusServer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverJob: Job? = null
    private var serverSocket: ServerSocket? = null
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _status = MutableStateFlow(LocalServerStatus(localIp = getDeviceLocalIp()))
    val status: StateFlow<LocalServerStatus> = _status.asStateFlow()

    fun start(port: Int, pairingCode: String, activeModel: String) {
        if (_status.value.running && _status.value.port == port) return
        stop()

        val ip = getDeviceLocalIp()
        serverJob = scope.launch {
            try {
                val socket = ServerSocket(port)
                serverSocket = socket
                appendLog("Servidor local iniciado em $ip:$port")
                _status.value = _status.value.copy(
                    running = true,
                    port = port,
                    localIp = ip,
                    error = null
                )

                while (isActive && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    launch {
                        client.use { conn ->
                            try {
                                val reader = BufferedReader(InputStreamReader(conn.getInputStream()))
                                val requestLine = reader.readLine() ?: return@use
                                val path = requestLine.split(" ").getOrNull(1) ?: "/"
                                val remote = conn.inetAddress?.hostAddress ?: "unknown"
                                val responseJson = when {
                                    path.startsWith("/health") -> JSONObject()
                                        .put("status", "ok")
                                        .put("engine", "OpenCode Pocket")
                                        .put("model", activeModel)
                                        .toString()
                                    path.startsWith("/status") -> JSONObject()
                                        .put("running", true)
                                        .put("port", port)
                                        .put("pairingHint", pairingCode.take(4) + "***")
                                        .put("activeModel", activeModel)
                                        .put("requests", _status.value.requestCount + 1)
                                        .toString()
                                    else -> JSONObject()
                                        .put("service", "opencode-pocket-local")
                                        .put("endpoints", org.json.JSONArray(listOf("/health", "/status")))
                                        .toString()
                                }
                                val bytes = responseJson.toByteArray(Charsets.UTF_8)
                                val headers = "HTTP/1.1 200 OK\r\n" +
                                    "Content-Type: application/json; charset=utf-8\r\n" +
                                    "Content-Length: ${bytes.size}\r\n" +
                                    "Connection: close\r\n\r\n"
                                val out = conn.getOutputStream()
                                out.write(headers.toByteArray(Charsets.UTF_8))
                                out.write(bytes)
                                out.flush()
                                _status.value = _status.value.copy(
                                    requestCount = _status.value.requestCount + 1
                                )
                                appendLog("200 GET $path <- $remote")
                            } catch (e: Exception) {
                                appendLog("Erro req: ${e.message ?: "falha"}")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Não foi possível abrir porta $port"
                appendLog("Falha: $msg")
                _status.value = _status.value.copy(running = false, error = msg)
            }
        }
    }

    fun stop() {
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        serverJob?.cancel()
        serverJob = null
        if (_status.value.running) {
            appendLog("Servidor local encerrado")
        }
        _status.value = _status.value.copy(running = false, localIp = getDeviceLocalIp())
    }

    fun refreshIp() {
        _status.value = _status.value.copy(localIp = getDeviceLocalIp())
    }

    private fun appendLog(entry: String) {
        val line = "[${timeFormat.format(Date())}] $entry"
        val updated = (listOf(line) + _status.value.logs).take(30)
        _status.value = _status.value.copy(logs = updated)
    }

    companion object {
        fun getDeviceLocalIp(): String {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val iface = interfaces.nextElement()
                    if (!iface.isUp || iface.isLoopback) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            return addr.hostAddress ?: "127.0.0.1"
                        }
                    }
                }
                "127.0.0.1"
            } catch (_: Exception) {
                "127.0.0.1"
            }
        }
    }
}
