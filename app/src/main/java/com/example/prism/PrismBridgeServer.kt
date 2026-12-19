package com.example.prism

import com.example.model.ChromaKeySettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicReference

/**
 * Embedded HTTP bridge server for PRISM Live Studio PC.
 * Serves:
 * - GET /video   : Live CameraX MJPEG stream for PRISM Web/Media Source
 * - GET /overlay : Transparent auto-refreshing HTML/CSS Lower-Third & Sticker overlay for PRISM Web Source
 * - GET /clip    : Latest exported InShot MP4 clip over Wi-Fi
 */
class PrismBridgeServer(private val port: Int = 8080) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val latestJpegFrame = AtomicReference<ByteArray?>(null)
    private val clientJobs = CopyOnWriteArrayList<Job>()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _connectedClients = MutableStateFlow(0)
    val connectedClients: StateFlow<Int> = _connectedClients.asStateFlow()

    private val _overlayText = MutableStateFlow("🔴 بث مباشر | PRISM Live Studio")
    val overlayText: StateFlow<String> = _overlayText.asStateFlow()

    private val _overlayAccentHex = MutableStateFlow("#FF3B6B")
    private val _overlayVisible = MutableStateFlow(true)
    private val _overlayInAnim = MutableStateFlow("fade")
    private val _overlayLoopAnim = MutableStateFlow("none")
    private val _overlayDurationMs = MutableStateFlow(600L)
    private val _overlayFontName = MutableStateFlow("")
    private val _overlayFontFilePath = MutableStateFlow<String?>(null)
    private val _chromaKey = MutableStateFlow(ChromaKeySettings())
    private val _latestClipPath = MutableStateFlow<String?>(null)

    val baseUrl: String
        get() {
            val ip = PrismLanScanner.getLocalIpv4Address() ?: "127.0.0.1"
            return "http://$ip:$port"
        }

    val videoStreamUrl: String get() = "$baseUrl/video"
    val overlayWebUrl: String get() = "$baseUrl/overlay"
    val exportedClipUrl: String get() = "$baseUrl/clip"

    fun start() {
        if (_isRunning.value) return
        acceptJob = scope.launch {
            val server = runCatching { ServerSocket(port) }.getOrNull() ?: return@launch
            serverSocket = server
            _isRunning.value = true
            while (isActive && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                val job = launch { handleClient(client) }
                clientJobs.add(job)
            }
            _isRunning.value = false
        }
    }

    fun stop() {
        _isRunning.value = false
        acceptJob?.cancel()
        acceptJob = null
        clientJobs.forEach { it.cancel() }
        clientJobs.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        _connectedClients.value = 0
    }

    fun updateFrame(jpegBytes: ByteArray) {
        latestJpegFrame.set(jpegBytes)
    }

    fun updateLiveOverlay(
        text: String,
        accentHex: String = "#FF3B6B",
        visible: Boolean = true,
        inAnim: String = "fade",
        loopAnim: String = "none",
        durationMs: Long = 600L,
        fontName: String = "",
        fontFilePath: String? = null
    ) {
        _overlayText.value = text
        _overlayAccentHex.value = accentHex
        _overlayVisible.value = visible
        _overlayInAnim.value = inAnim
        _overlayLoopAnim.value = loopAnim
        _overlayDurationMs.value = durationMs.coerceIn(200L, 2500L)
        _overlayFontName.value = fontName
        _overlayFontFilePath.value = fontFilePath
        if (!_isRunning.value) start()
    }

    fun publishExportedClip(filePath: String) {
        _latestClipPath.value = filePath
        if (!_isRunning.value) start()
    }

    fun updateLiveChromaKey(settings: ChromaKeySettings) {
        _chromaKey.value = settings
    }

    private suspend fun handleClient(socket: Socket) {
        _connectedClients.value = _connectedClients.value + 1
        try {
            socket.soTimeout = 6000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val requestLine = reader.readLine().orEmpty()
            val out: OutputStream = socket.getOutputStream()

            when {
                requestLine.contains("GET /video") -> streamMjpeg(socket, out)
                requestLine.contains("GET /api/overlay") -> serveOverlayJson(out)
                requestLine.contains("GET /overlay") -> serveOverlayHtml(out)
                requestLine.contains("GET /font") -> serveOverlayFont(out)
                requestLine.contains("GET /clip") -> serveLatestClip(out)
                else -> serveCameraHtml(out)
            }
        } catch (_: Throwable) {
            // Client closed cleanly
        } finally {
            _connectedClients.value = (_connectedClients.value - 1).coerceAtLeast(0)
            runCatching { socket.close() }
        }
    }

    private suspend fun streamMjpeg(socket: Socket, out: OutputStream) {
        val headers = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Connection: close\r\n")
            append("Cache-Control: no-cache, private\r\n")
            append("Pragma: no-cache\r\n")
            append("Content-Type: multipart/x-mixed-replace; boundary=prismframe\r\n\r\n")
        }
        out.write(headers.toByteArray(Charsets.US_ASCII))
        out.flush()

        while (scope.isActive && !socket.isClosed && _isRunning.value) {
            val frame = latestJpegFrame.get()
            if (frame != null && frame.isNotEmpty()) {
                val partHeader =
                    "--prismframe\r\nContent-Type: image/jpeg\r\nContent-Length: ${frame.size}\r\n\r\n"
                out.write(partHeader.toByteArray(Charsets.US_ASCII))
                out.write(frame)
                out.write("\r\n".toByteArray(Charsets.US_ASCII))
                out.flush()
            }
            delay(45L)
        }
    }

    private fun serveOverlayJson(out: OutputStream) {
        val ck = _chromaKey.value
        val json = JSONObject()
            .put("text", _overlayText.value)
            .put("accent", _overlayAccentHex.value)
            .put("visible", _overlayVisible.value)
            .put("inAnim", _overlayInAnim.value)
            .put("loopAnim", _overlayLoopAnim.value)
            .put("durationMs", _overlayDurationMs.value)
            .put("fontName", _overlayFontName.value)
            .put("hasCustomFont", !_overlayFontFilePath.value.isNullOrBlank())
            .put("chromaEnabled", ck.enabled)
            .put("chromaColorHex", String.format("#%06X", (ck.keyColorHex and 0xFFFFFFL)))
            .put("chromaSimilarity", ck.similarity)
            .put("chromaSmoothness", ck.smoothness)
            .toString()
        val bytes = json.toByteArray(Charsets.UTF_8)
        val resp = "HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nAccess-Control-Allow-Origin: *\r\nContent-Length: ${bytes.size}\r\n\r\n"
        out.write(resp.toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }

    private fun serveOverlayHtml(out: OutputStream) {
        val html = """
            <!DOCTYPE html>
            <html dir="rtl" lang="ar">
            <head>
            <meta charset="utf-8" />
            <style>
              ${if (!_overlayFontFilePath.value.isNullOrBlank()) "@font-face { font-family: 'CutLiveCustom'; src: url('/font'); }" else ""}
              body { margin:0; background:transparent; font-family:${if (!_overlayFontFilePath.value.isNullOrBlank()) "'CutLiveCustom', sans-serif" else "sans-serif"}; overflow:hidden; }
              #bar {
                position:fixed; bottom:36px; left:50%; transform:translateX(-50%);
                padding:14px 28px; border-radius:16px;
                background:rgba(12,16,28,0.88); color:#fff; font-size:28px; font-weight:700;
                border:2px solid #00E5FF; box-shadow:0 12px 32px rgba(0,229,255,0.28);
                transition:opacity 0.25s ease;
              }
              @keyframes anim_fade { from { opacity:0; } to { opacity:1; } }
              @keyframes anim_scale_up { from { opacity:0; transform:translateX(-50%) scale(0.4); } to { opacity:1; transform:translateX(-50%) scale(1); } }
              @keyframes anim_slide_up { from { opacity:0; transform:translate(-50%, 40px); } to { opacity:1; transform:translate(-50%, 0); } }
              @keyframes anim_slide_down { from { opacity:0; transform:translate(-50%, -40px); } to { opacity:1; transform:translate(-50%, 0); } }
              @keyframes anim_slide_right { from { opacity:0; transform:translate(-90%, 0); } to { opacity:1; transform:translate(-50%, 0); } }
              @keyframes anim_slide_left { from { opacity:0; transform:translate(-10%, 0); } to { opacity:1; transform:translate(-50%, 0); } }
              @keyframes loop_pulse { 0%,100% { transform:translateX(-50%) scale(1); } 50% { transform:translateX(-50%) scale(1.07); } }
              @keyframes loop_float { 0%,100% { transform:translate(-50%, 0); } 50% { transform:translate(-50%, -8px); } }
              @keyframes loop_swing { 0%,100% { transform:translateX(-50%) rotate(-3deg); } 50% { transform:translateX(-50%) rotate(3deg); } }
              @keyframes loop_neon_blink { 0%,100% { opacity:1; } 50% { opacity:0.45; } }
            </style>
            </head>
            <body>
              <div id="bar">${_overlayText.value}</div>
              <script>
                let lastSignature = '';
                setInterval(async () => {
                  try {
                    const r = await fetch('/api/overlay');
                    const d = await r.json();
                    const el = document.getElementById('bar');
                    const sig = [d.text, d.inAnim, d.loopAnim, d.durationMs].join('|');
                    if (sig !== lastSignature) {
                      lastSignature = sig;
                      el.textContent = d.text || '';
                      el.style.borderColor = d.accent || '#00E5FF';
                      el.style.opacity = d.visible ? '1' : '0';
                      const dur = ((d.durationMs || 600) / 1000) + 's';
                      const inMap = {
                        fade:'anim_fade', scale_up:'anim_scale_up', slide_up:'anim_slide_up',
                        slide_down:'anim_slide_down', slide_right:'anim_slide_right', slide_left:'anim_slide_left'
                      };
                      const loopMap = {
                        pulse:'loop_pulse 1.1s infinite ease-in-out',
                        heartbeat:'loop_pulse 0.9s infinite ease-in-out',
                        float:'loop_float 1.4s infinite ease-in-out',
                        swing:'loop_swing 1.2s infinite ease-in-out',
                        bounce:'loop_float 0.8s infinite ease-in-out',
                        neon_blink:'loop_neon_blink 0.8s infinite ease-in-out'
                      };
                      const parts = [];
                      if (inMap[d.inAnim]) parts.push(inMap[d.inAnim] + ' ' + dur + ' ease-out');
                      if (loopMap[d.loopAnim]) parts.push(loopMap[d.loopAnim]);
                      el.style.animation = 'none';
                      void el.offsetWidth;
                      el.style.animation = parts.join(', ');
                    }
                  } catch(e) {}
                }, 800);
              </script>
            </body>
            </html>
        """.trimIndent()
        val bytes = html.toByteArray(Charsets.UTF_8)
        val resp = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\n\r\n"
        out.write(resp.toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }

    private fun serveOverlayFont(out: OutputStream) {
        val path = _overlayFontFilePath.value
        val file = path?.let { File(it) }
        if (file == null || !file.exists()) {
            val msg = "No custom font uploaded."
            val resp = "HTTP/1.1 404 Not Found\r\nContent-Length: ${msg.length}\r\n\r\n$msg"
            out.write(resp.toByteArray(Charsets.US_ASCII))
            out.flush()
            return
        }
        val contentType = if (file.name.endsWith(".otf", ignoreCase = true)) "font/otf" else "font/ttf"
        val header = "HTTP/1.1 200 OK\r\nContent-Type: $contentType\r\nAccess-Control-Allow-Origin: *\r\nContent-Length: ${file.length()}\r\n\r\n"
        out.write(header.toByteArray(Charsets.US_ASCII))
        FileInputStream(file).use { fis ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = fis.read(buf)
                if (read <= 0) break
                out.write(buf, 0, read)
            }
        }
        out.flush()
    }

    private fun serveLatestClip(out: OutputStream) {
        val path = _latestClipPath.value
        val file = path?.let { File(it) }
        if (file == null || !file.exists()) {
            val msg = "No exported clip published yet."
            val resp = "HTTP/1.1 404 Not Found\r\nContent-Length: ${msg.length}\r\n\r\n$msg"
            out.write(resp.toByteArray(Charsets.US_ASCII))
            out.flush()
            return
        }
        val header = "HTTP/1.1 200 OK\r\nContent-Type: video/mp4\r\nContent-Length: ${file.length()}\r\n\r\n"
        out.write(header.toByteArray(Charsets.US_ASCII))
        FileInputStream(file).use { fis ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = fis.read(buf)
                if (read <= 0) break
                out.write(buf, 0, read)
            }
        }
        out.flush()
    }

    private fun serveCameraHtml(out: OutputStream) {
        val ck = _chromaKey.value
        val r = ((ck.keyColorHex shr 16) and 0xFF).toInt()
        val g = ((ck.keyColorHex shr 8) and 0xFF).toInt()
        val b = (ck.keyColorHex and 0xFF).toInt()
        val html = """
            <!DOCTYPE html>
            <html>
            <body style="margin:0;background:transparent;display:flex;justify-content:center;align-items:center;height:100vh;overflow:hidden;">
              <img id="srcImg" src="/video" crossorigin="anonymous" style="display:${if (ck.enabled) "none" else "block"};max-width:100%;max-height:100%;object-fit:contain;" />
              <canvas id="ckCanvas" style="display:${if (ck.enabled) "block" else "none"};max-width:100%;max-height:100%;object-fit:contain;"></canvas>
              <script>
                const enabled = ${ck.enabled};
                if (enabled) {
                  const img = document.getElementById('srcImg');
                  const canvas = document.getElementById('ckCanvas');
                  const ctx = canvas.getContext('2d', { willReadFrequently: true });
                  const keyR = $r, keyG = $g, keyB = $b;
                  const threshold = ${(ck.similarity * 220f).toInt()};
                  const feather = ${(ck.smoothness * 140f).toInt().coerceAtLeast(10)};
                  function render() {
                    if (img.naturalWidth > 0) {
                      if (canvas.width !== img.naturalWidth) {
                        canvas.width = img.naturalWidth;
                        canvas.height = img.naturalHeight;
                      }
                      ctx.drawImage(img, 0, 0);
                      const frame = ctx.getImageData(0, 0, canvas.width, canvas.height);
                      const d = frame.data;
                      for (let i = 0; i < d.length; i += 4) {
                        const dist = Math.hypot(d[i] - keyR, d[i+1] - keyG, d[i+2] - keyB);
                        if (dist < threshold) {
                          d[i+3] = 0;
                        } else if (dist < threshold + feather) {
                          d[i+3] = Math.round(((dist - threshold) / feather) * 255);
                        }
                      }
                      ctx.putImageData(frame, 0, 0);
                    }
                    requestAnimationFrame(render);
                  }
                  requestAnimationFrame(render);
                }
              </script>
            </body>
            </html>
        """.trimIndent()
        val bytes = html.toByteArray(Charsets.UTF_8)
        val resp = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\n\r\n"
        out.write(resp.toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }
}
