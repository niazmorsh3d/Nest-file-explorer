package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder

data class WifiServerState(
  val isRunning: Boolean = false,
  val url: String = "",
  val port: Int = 8080,
  val sharedRootName: String = "",
  val error: String? = null,
)

class LocalWifiFileServer(private val context: Context) {

  private val _state = MutableStateFlow(WifiServerState())
  val state: StateFlow<WifiServerState> = _state.asStateFlow()

  private var serverSocket: ServerSocket? = null
  private var serverJob: Job? = null

  fun start(rootDir: File, scope: CoroutineScope) {
    stop()
    serverJob = scope.launch(Dispatchers.IO) {
      var socket: ServerSocket? = null
      var boundPort = 8080
      for (port in 8080..8090) {
        try {
          socket = ServerSocket(port)
          boundPort = port
          break
        } catch (_: Exception) {
          // try next port
        }
      }

      if (socket == null) {
        _state.value = WifiServerState(error = "Unable to bind HTTP port (8080–8090).")
        return@launch
      }

      serverSocket = socket
      val ip = getDeviceIpv4() ?: "127.0.0.1"
      _state.value = WifiServerState(
        isRunning = true,
        url = "http://$ip:$boundPort",
        port = boundPort,
        sharedRootName = rootDir.name,
        error = null,
      )

      while (isActive && !socket.isClosed) {
        try {
          val client = socket.accept()
          launch(Dispatchers.IO) {
            handleClient(client, rootDir)
          }
        } catch (_: Exception) {
          break
        }
      }
    }
  }

  fun stop() {
    serverJob?.cancel()
    serverJob = null
    try {
      serverSocket?.close()
    } catch (_: Exception) {
    }
    serverSocket = null
    _state.value = WifiServerState(isRunning = false)
  }

  private fun handleClient(client: Socket, rootDir: File) {
    client.use { socket ->
      val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
      val requestLine = reader.readLine() ?: return
      val parts = requestLine.split(" ")
      if (parts.size < 2) return
      val rawPath = parts[1].substringBefore("?")
      val decodedPath = URLDecoder.decode(rawPath, "UTF-8")

      val target = if (decodedPath == "/" || decodedPath.isBlank()) {
        rootDir
      } else {
        File(rootDir, decodedPath.trimStart('/'))
      }

      val canonicalRoot = rootDir.canonicalPath
      val canonicalTarget = target.canonicalPath
      val out = BufferedOutputStream(socket.getOutputStream())

      if (!canonicalTarget.startsWith(canonicalRoot) || !target.exists()) {
        val body = "<h1>404 Not Found</h1>".toByteArray()
        out.write("HTTP/1.1 404 Not Found\r\nContent-Type: text/html\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
        out.write(body)
        out.flush()
        return
      }

      if (target.isDirectory) {
        val html = buildDirectoryHtml(rootDir, target)
        val bytes = html.toByteArray(Charsets.UTF_8)
        out.write(
          "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray()
        )
        out.write(bytes)
        out.flush()
      } else {
        val mime = FileRepository.getMimeType(target)
        val length = target.length()
        out.write(
          ("HTTP/1.1 200 OK\r\n" +
            "Content-Type: $mime\r\n" +
            "Content-Length: $length\r\n" +
            "Content-Disposition: inline; filename=\"${target.name}\"\r\n" +
            "Connection: close\r\n\r\n").toByteArray()
        )
        FileInputStream(target).use { fis ->
          fis.copyTo(out)
        }
        out.flush()
      }
    }
  }

  private fun buildDirectoryHtml(rootDir: File, current: File): String {
    val relPath = current.canonicalPath.removePrefix(rootDir.canonicalPath).ifEmpty { "/" }
    val items = current.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })).orEmpty()
    val rows = buildString {
      if (current.canonicalPath != rootDir.canonicalPath) {
        val parentRel = current.parentFile?.canonicalPath?.removePrefix(rootDir.canonicalPath)?.ifEmpty { "/" } ?: "/"
        append("<li><a href=\"${encodePath(parentRel)}\">⬅ .. (Parent Folder)</a></li>")
      }
      for (item in items) {
        if (item.name.startsWith(".")) continue
        val itemRel = item.canonicalPath.removePrefix(rootDir.canonicalPath)
        val icon = if (item.isDirectory) "📁" else "📄"
        val size = if (item.isDirectory) "Folder" else FileRepository.formatBytes(item.length())
        append("<li><a href=\"${encodePath(itemRel)}\">$icon ${escapeHtml(item.name)}</a> <span>($size)</span></li>")
      }
    }
    return """
      <!DOCTYPE html>
      <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1"/>
        <title>Nest - Wi-Fi Share</title>
        <style>
          body{font-family:system-ui,-apple-system,sans-serif;max-width:760px;margin:24px auto;padding:0 16px;background:#f8fafc;color:#0f172a}
          header{background:#1ea3d3;color:#fff;padding:18px 22px;border-radius:14px;margin-bottom:20px}
          ul{list-style:none;padding:0;background:#fff;border-radius:14px;border:1px solid #e2e8f0;overflow:hidden}
          li{padding:12px 16px;border-bottom:1px solid #f1f5f9;display:flex;justify-content:space-between;align-items:center}
          li:last-child{border-bottom:none}
          a{text-decoration:none;color:#0284c7;font-weight:500}
          span{color:#64748b;font-size:13px}
        </style>
      </head>
      <body>
        <header><h2 style="margin:0">Nest Wi-Fi Share</h2><p style="margin:6px 0 0;opacity:.9">Path: ${escapeHtml(relPath)}</p></header>
        <ul>$rows</ul>
      </body>
      </html>
    """.trimIndent()
  }

  private fun encodePath(rel: String): String =
    rel.split("/").joinToString("/") { seg ->
      if (seg.isEmpty()) "" else URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
    }.ifEmpty { "/" }

  private fun escapeHtml(text: String): String =
    text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

  private fun getDeviceIpv4(): String? {
    try {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      val lp: LinkProperties? = cm?.getLinkProperties(cm.activeNetwork)
      lp?.linkAddresses?.forEach { addr ->
        val inet = addr.address
        if (inet is Inet4Address && !inet.isLoopbackAddress) {
          return inet.hostAddress
        }
      }
    } catch (_: Exception) {
    }
    try {
      val interfaces = NetworkInterface.getNetworkInterfaces()
      while (interfaces.hasMoreElements()) {
        val intf = interfaces.nextElement()
        val addrs = intf.inetAddresses
        while (addrs.hasMoreElements()) {
          val addr = addrs.nextElement()
          if (addr is Inet4Address && !addr.isLoopbackAddress) {
            return addr.hostAddress
          }
        }
      }
    } catch (_: Exception) {
    }
    return null
  }
}
