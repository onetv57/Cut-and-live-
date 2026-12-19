package com.example.live

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Minimal pure-Kotlin RTMP / RTMPS (TLS) publisher client.
 * Performs the real RTMP handshake, AMF0 connect/publish commands, and streams
 * H.264 (AVC) and AAC packets directly to YouTube, Twitch, Facebook, Kick, TikTok, or custom RTMP servers.
 */
class RtmpProtocolClient(
    private val serverUrl: String,
    private val streamKey: String,
    private val connectTimeoutMs: Int = 8_000
) {
    private var socket: Socket? = null
    private var input: BufferedInputStream? = null
    private var output: BufferedOutputStream? = null
    private var streamId: Int = 1
    private var connected: Boolean = false
    private val writeLock = Any()

    val isConnected: Boolean
        get() = connected && socket?.isConnected == true && socket?.isClosed == false

    fun connect() {
        val parsed = parseRtmpUrl(serverUrl)
            ?: throw IOException("رابط RTMP غير صالح: يجب أن يبدأ بـ rtmp:// أو rtmps://")
        val cleanKey = streamKey.trim()
        if (cleanKey.isEmpty()) {
            throw IOException("مفتاح البث (Stream Key) فارغ")
        }

        val sock = if (parsed.useTls) {
            val base = SSLSocketFactory.getDefault().createSocket() as SSLSocket
            base.connect(InetSocketAddress(parsed.host, parsed.port), connectTimeoutMs)
            base.soTimeout = 10_000
            base.startHandshake()
            base
        } else {
            Socket().apply {
                connect(InetSocketAddress(parsed.host, parsed.port), connectTimeoutMs)
                soTimeout = 10_000
                tcpNoDelay = true
            }
        }

        socket = sock
        input = BufferedInputStream(sock.getInputStream())
        output = BufferedOutputStream(sock.getOutputStream())

        performHandshake()
        sendConnectCommand(parsed.app, serverUrl.trim())
        readCommandReplies(expectedCount = 1)

        sendAmf0Command(
            chunkStreamId = 3,
            command = "releaseStream",
            transactionId = 2.0,
            commandObject = null,
            args = listOf(cleanKey)
        )
        sendAmf0Command(
            chunkStreamId = 3,
            command = "FCPublish",
            transactionId = 3.0,
            commandObject = null,
            args = listOf(cleanKey)
        )
        sendAmf0Command(
            chunkStreamId = 3,
            command = "createStream",
            transactionId = 4.0,
            commandObject = null,
            args = emptyList()
        )
        readCommandReplies(expectedCount = 1)

        sendAmf0Command(
            chunkStreamId = 4,
            messageStreamId = streamId,
            command = "publish",
            transactionId = 5.0,
            commandObject = null,
            args = listOf(cleanKey, "live")
        )
        connected = true
    }

    fun sendAvcSequenceHeader(sps: ByteArray, pps: ByteArray, timestampMs: Int = 0) {
        if (!isConnected) return
        val spsClean = stripStartCode(sps)
        val ppsClean = stripStartCode(pps)
        if (spsClean.size < 4 || ppsClean.isEmpty()) return

        val baos = ByteArrayOutputStream()
        baos.write(0x17) // keyframe + AVC
        baos.write(0x00) // AVC sequence header
        baos.write(byteArrayOf(0x00, 0x00, 0x00)) // composition time = 0

        // AVCDecoderConfigurationRecord
        baos.write(0x01) // configurationVersion
        baos.write(spsClean[1].toInt()) // AVCProfileIndication
        baos.write(spsClean[2].toInt()) // profile_compatibility
        baos.write(spsClean[3].toInt()) // AVCLevelIndication
        baos.write(0xFF) // lengthSizeMinusOne = 3 (4-byte NAL lengths)
        baos.write(0xE1) // numOfSequenceParameterSets = 1
        writeUint16(baos, spsClean.size)
        baos.write(spsClean)
        baos.write(0x01) // numOfPictureParameterSets = 1
        writeUint16(baos, ppsClean.size)
        baos.write(ppsClean)

        writeChunkedMessage(
            chunkStreamId = 6,
            messageTypeId = 0x09, // Video
            messageStreamId = streamId,
            timestampMs = timestampMs,
            payload = baos.toByteArray()
        )
    }

    fun sendVideoFrame(annexBNalu: ByteArray, isKeyFrame: Boolean, timestampMs: Int) {
        if (!isConnected) return
        val nalus = splitAnnexBNalus(annexBNalu)
        if (nalus.isEmpty()) return

        val baos = ByteArrayOutputStream()
        baos.write(if (isKeyFrame) 0x17 else 0x27)
        baos.write(0x01) // AVC NALU
        baos.write(byteArrayOf(0x00, 0x00, 0x00))
        for (nalu in nalus) {
            if (nalu.isEmpty()) continue
            writeUint32(baos, nalu.size)
            baos.write(nalu)
        }
        if (baos.size() <= 5) return

        writeChunkedMessage(
            chunkStreamId = 6,
            messageTypeId = 0x09,
            messageStreamId = streamId,
            timestampMs = timestampMs,
            payload = baos.toByteArray()
        )
    }

    fun sendAacSequenceHeader(audioSpecificConfig: ByteArray, timestampMs: Int = 0) {
        if (!isConnected) return
        val baos = ByteArrayOutputStream()
        baos.write(0xAF) // AAC, 44kHz, 16-bit, stereo flag (standard FLV marker)
        baos.write(0x00) // AAC sequence header
        baos.write(audioSpecificConfig)

        writeChunkedMessage(
            chunkStreamId = 4,
            messageTypeId = 0x08, // Audio
            messageStreamId = streamId,
            timestampMs = timestampMs,
            payload = baos.toByteArray()
        )
    }

    fun sendAacFrame(rawAac: ByteArray, timestampMs: Int) {
        if (!isConnected || rawAac.isEmpty()) return
        val baos = ByteArrayOutputStream()
        baos.write(0xAF)
        baos.write(0x01) // Raw AAC frame
        baos.write(rawAac)

        writeChunkedMessage(
            chunkStreamId = 4,
            messageTypeId = 0x08,
            messageStreamId = streamId,
            timestampMs = timestampMs,
            payload = baos.toByteArray()
        )
    }

    fun disconnect() {
        connected = false
        runCatching { input?.close() }
        runCatching { output?.close() }
        runCatching { socket?.close() }
        input = null
        output = null
        socket = null
    }

    private fun performHandshake() {
        val out = output ?: throw IOException("مخرج RTMP غير مهيأ")
        val inp = input ?: throw IOException("مدخل RTMP غير مهيأ")

        val c1 = ByteArray(1536)
        Random().nextBytes(c1)
        c1[0] = 0; c1[1] = 0; c1[2] = 0; c1[3] = 0
        c1[4] = 0; c1[5] = 0; c1[6] = 0; c1[7] = 0

        out.write(0x03) // C0
        out.write(c1)   // C1
        out.flush()

        val s0 = inp.read()
        if (s0 != 0x03) {
            throw IOException("رد خادم RTMP غير متوقع (S0=$s0)")
        }
        val s1 = readFully(inp, 1536)
        val s2 = ByteArray(1536)
        readFullyInto(inp, s2)

        // C2 echoes S1
        out.write(s1)
        out.flush()
    }

    private fun sendConnectCommand(app: String, tcUrl: String) {
        val obj = linkedMapOf<String, Any>(
            "app" to app,
            "type" to "nonprivate",
            "flashVer" to "FMLE/3.0 (compatible; CutAndLive/1.0)",
            "tcUrl" to tcUrl,
            "fpad" to false,
            "capabilities" to 15.0,
            "audioCodecs" to 0x0400.toDouble(),
            "videoCodecs" to 0x0080.toDouble(),
            "videoFunction" to 1.0
        )
        sendAmf0Command(
            chunkStreamId = 3,
            command = "connect",
            transactionId = 1.0,
            commandObject = obj,
            args = emptyList()
        )
    }

    private fun readCommandReplies(expectedCount: Int) {
        val inp = input ?: return
        var seen = 0
        var attempts = 0
        while (seen < expectedCount && attempts < 12) {
            attempts++
            val first = inp.read()
            if (first < 0) throw EOFException("أغلق خادم RTMP الاتصال أثناء المصادقة")
            val fmt = (first shr 6) and 0x03
            val headerLen = when (fmt) {
                0 -> 11
                1 -> 7
                2 -> 3
                else -> 0
            }
            val header = if (headerLen > 0) readFully(inp, headerLen) else ByteArray(0)
            var msgLen = 0
            var msgType = 0
            if (headerLen >= 7) {
                msgLen = ((header[3].toInt() and 0xFF) shl 16) or
                    ((header[4].toInt() and 0xFF) shl 8) or
                    (header[5].toInt() and 0xFF)
                msgType = header[6].toInt() and 0xFF
            }
            if (msgLen > 0 && msgLen <= 65536) {
                val payload = readFully(inp, msgLen.coerceAtMost(4096))
                if (msgLen > 4096) readFully(inp, msgLen - 4096)
                if (msgType == 0x14) { // AMF0 command (_result / _error)
                    val text = payload.decodeToString()
                    if (text.contains("_error")) {
                        throw IOException("رفض خادم RTMP الاتصال — تحقق من الرابط أو مفتاح البث")
                    }
                    if (text.contains("_result")) {
                        seen++
                    }
                }
            }
        }
    }

    private fun sendAmf0Command(
        chunkStreamId: Int,
        command: String,
        transactionId: Double,
        commandObject: Map<String, Any>?,
        args: List<Any>,
        messageStreamId: Int = 0
    ) {
        val baos = ByteArrayOutputStream()
        writeAmf0String(baos, command)
        writeAmf0Number(baos, transactionId)
        if (commandObject == null) {
            baos.write(0x05) // AMF0 null
        } else {
            baos.write(0x03) // AMF0 object
            commandObject.forEach { (k, v) ->
                writeUint16(baos, k.length)
                baos.write(k.toByteArray(Charsets.UTF_8))
                when (v) {
                    is String -> writeAmf0String(baos, v)
                    is Number -> writeAmf0Number(baos, v.toDouble())
                    is Boolean -> {
                        baos.write(0x01)
                        baos.write(if (v) 1 else 0)
                    }
                }
            }
            baos.write(byteArrayOf(0x00, 0x00, 0x09)) // Object end
        }
        for (arg in args) {
            when (arg) {
                is String -> writeAmf0String(baos, arg)
                is Number -> writeAmf0Number(baos, arg.toDouble())
            }
        }

        writeChunkedMessage(
            chunkStreamId = chunkStreamId,
            messageTypeId = 0x14, // AMF0 command
            messageStreamId = messageStreamId,
            timestampMs = 0,
            payload = baos.toByteArray()
        )
    }

    private fun writeChunkedMessage(
        chunkStreamId: Int,
        messageTypeId: Int,
        messageStreamId: Int,
        timestampMs: Int,
        payload: ByteArray
    ) {
        synchronized(writeLock) {
            val out = output ?: return
            val maxChunkSize = 128
            val ts = timestampMs.coerceAtLeast(0)
            val extTs = ts >= 0xFFFFFF

            // Chunk Basic Header (fmt = 0)
            out.write(chunkStreamId and 0x3F)
            // Message Header (11 bytes)
            val headerTs = if (extTs) 0xFFFFFF else ts
            out.write((headerTs shr 16) and 0xFF)
            out.write((headerTs shr 8) and 0xFF)
            out.write(headerTs and 0xFF)
            out.write((payload.size shr 16) and 0xFF)
            out.write((payload.size shr 8) and 0xFF)
            out.write(payload.size and 0xFF)
            out.write(messageTypeId and 0xFF)
            // Stream ID (little endian)
            out.write(messageStreamId and 0xFF)
            out.write((messageStreamId shr 8) and 0xFF)
            out.write((messageStreamId shr 16) and 0xFF)
            out.write((messageStreamId shr 24) and 0xFF)

            if (extTs) {
                out.write((ts shr 24) and 0xFF)
                out.write((ts shr 16) and 0xFF)
                out.write((ts shr 8) and 0xFF)
                out.write(ts and 0xFF)
            }

            var offset = 0
            while (offset < payload.size) {
                val len = (payload.size - offset).coerceAtMost(maxChunkSize)
                out.write(payload, offset, len)
                offset += len
                if (offset < payload.size) {
                    // Continuation chunk (fmt = 3)
                    out.write(0xC0 or (chunkStreamId and 0x3F))
                }
            }
            out.flush()
        }
    }

    private fun writeAmf0String(baos: ByteArrayOutputStream, s: String) {
        val bytes = s.toByteArray(Charsets.UTF_8)
        baos.write(0x02)
        writeUint16(baos, bytes.size)
        baos.write(bytes)
    }

    private fun writeAmf0Number(baos: ByteArrayOutputStream, v: Double) {
        baos.write(0x00)
        val buf = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putDouble(v)
        baos.write(buf.array())
    }

    private fun writeUint16(baos: ByteArrayOutputStream, value: Int) {
        baos.write((value shr 8) and 0xFF)
        baos.write(value and 0xFF)
    }

    private fun writeUint32(baos: ByteArrayOutputStream, value: Int) {
        baos.write((value shr 24) and 0xFF)
        baos.write((value shr 16) and 0xFF)
        baos.write((value shr 8) and 0xFF)
        baos.write(value and 0xFF)
    }

    private fun readFully(inp: BufferedInputStream, len: Int): ByteArray {
        val buf = ByteArray(len)
        readFullyInto(inp, buf)
        return buf
    }

    private fun readFullyInto(inp: BufferedInputStream, buf: ByteArray) {
        var read = 0
        while (read < buf.size) {
            val n = inp.read(buf, read, buf.size - read)
            if (n < 0) throw EOFException("انتهى اتصال RTMP بشكل مفاجئ")
            read += n
        }
    }

    private fun stripStartCode(data: ByteArray): ByteArray {
        return when {
            data.size >= 4 && data[0] == 0.toByte() && data[1] == 0.toByte() && data[2] == 0.toByte() && data[3] == 1.toByte() ->
                data.copyOfRange(4, data.size)
            data.size >= 3 && data[0] == 0.toByte() && data[1] == 0.toByte() && data[2] == 1.toByte() ->
                data.copyOfRange(3, data.size)
            else -> data
        }
    }

    private fun splitAnnexBNalus(data: ByteArray): List<ByteArray> {
        val results = mutableListOf<ByteArray>()
        var i = 0
        var start = -1
        while (i < data.size - 2) {
            val is4 = i < data.size - 3 && data[i] == 0.toByte() && data[i + 1] == 0.toByte() &&
                data[i + 2] == 0.toByte() && data[i + 3] == 1.toByte()
            val is3 = !is4 && data[i] == 0.toByte() && data[i + 1] == 0.toByte() && data[i + 2] == 1.toByte()
            if (is4 || is3) {
                if (start >= 0 && i > start) {
                    results.add(data.copyOfRange(start, i))
                }
                i += if (is4) 4 else 3
                start = i
                continue
            }
            i++
        }
        if (start >= 0 && start < data.size) {
            results.add(data.copyOfRange(start, data.size))
        } else if (results.isEmpty() && data.isNotEmpty()) {
            results.add(data)
        }
        return results
    }

    private data class ParsedRtmpUrl(
        val useTls: Boolean,
        val host: String,
        val port: Int,
        val app: String
    )

    private fun parseRtmpUrl(rawUrl: String): ParsedRtmpUrl? {
        val trimmed = rawUrl.trim()
        val lower = trimmed.lowercase()
        val useTls = when {
            lower.startsWith("rtmps://") -> true
            lower.startsWith("rtmp://") -> false
            else -> return null
        }
        val withoutScheme = trimmed.substringAfter("://")
        val hostPortPart = withoutScheme.substringBefore('/')
        if (hostPortPart.isBlank()) return null

        val host = hostPortPart.substringBefore(':')
        val port = if (':' in hostPortPart) {
            hostPortPart.substringAfter(':').toIntOrNull() ?: if (useTls) 443 else 1935
        } else {
            if (useTls) 443 else 1935
        }
        val app = withoutScheme.substringAfter('/', missingDelimiterValue = "live").trim('/')
            .ifBlank { "live" }
        return ParsedRtmpUrl(useTls, host, port, app)
    }
}
