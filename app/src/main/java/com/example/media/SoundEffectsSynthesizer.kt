package com.example.media

import android.content.Context
import android.net.Uri
import com.example.model.BuiltInBgmPreset
import com.example.model.BuiltInSfxPreset
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates clean 44.1kHz PCM16 WAV files on-device for built-in Sound Effects (SFX),
 * royalty-free background music loops, and timed silence offsets for Media3 Transformer export.
 */
object SoundEffectsSynthesizer {

    private const val SAMPLE_RATE = 44100

    fun getOrCreateSfxUri(context: Context, preset: BuiltInSfxPreset): Uri {
        val dir = File(context.filesDir, "audio_presets").apply { mkdirs() }
        val file = File(dir, "${preset.id}.wav")
        if (!file.exists() || file.length() < 128L) {
            val samples = synthesizeSfxSamples(preset)
            writeMonoWav(file, samples, SAMPLE_RATE)
        }
        return Uri.fromFile(file)
    }

    fun getOrCreateBgmUri(context: Context, preset: BuiltInBgmPreset): Uri {
        val dir = File(context.filesDir, "audio_presets").apply { mkdirs() }
        val file = File(dir, "${preset.id}.wav")
        if (!file.exists() || file.length() < 128L) {
            val samples = synthesizeBgmLoop(preset)
            writeMonoWav(file, samples, SAMPLE_RATE)
        }
        return Uri.fromFile(file)
    }

    fun createSilenceWavFile(context: Context, durationMs: Long, tag: String): Uri {
        val dir = File(context.cacheDir, "audio_gaps").apply { mkdirs() }
        val clampedMs = durationMs.coerceIn(50L, 60_000L)
        val file = File(dir, "gap_${tag}_${clampedMs}.wav")
        if (!file.exists()) {
            val rate = 16000
            val count = ((clampedMs * rate) / 1000L).toInt().coerceAtLeast(160)
            writeMonoWav(file, ShortArray(count), rate)
        }
        return Uri.fromFile(file)
    }

    private fun synthesizeSfxSamples(preset: BuiltInSfxPreset): ShortArray {
        val totalSamples = ((preset.durationMs * SAMPLE_RATE) / 1000L).toInt().coerceAtLeast(1000)
        val out = ShortArray(totalSamples)
        val rng = Random(preset.id.hashCode())
        var lp = 0.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val norm = i.toDouble() / totalSamples
            val signal = when (preset) {
                BuiltInSfxPreset.WHOOSH -> {
                    val env = sin(PI * norm).pow(1.4)
                    val white = rng.nextDouble(-1.0, 1.0)
                    val alpha = 0.04 + 0.22 * sin(PI * norm)
                    lp += alpha * (white - lp)
                    lp * env * 1.4
                }
                BuiltInSfxPreset.FAST_SWIPE -> {
                    val env = sin(PI * norm).pow(2.0)
                    val white = rng.nextDouble(-1.0, 1.0)
                    val alpha = 0.12 + 0.55 * norm
                    lp += alpha * (white - lp)
                    val sweep = sin(2.0 * PI * (300.0 + 1800.0 * norm * norm) * t) * 0.25
                    (lp * 1.15 + sweep) * env
                }
                BuiltInSfxPreset.RISER -> {
                    val env = norm.pow(1.6) * (1.0 - (norm - 0.94).coerceAtLeast(0.0) * 16.0).coerceIn(0.0, 1.0)
                    val freq = 110.0 + 1400.0 * norm * norm
                    val tone = sin(2.0 * PI * freq * t) * 0.45
                    val white = rng.nextDouble(-1.0, 1.0)
                    lp += (0.04 + 0.45 * norm) * (white - lp)
                    (tone + lp * 0.8) * env
                }
                BuiltInSfxPreset.CINEMATIC_BOOM -> {
                    val env = exp(-t * 2.1) * (1.0 - exp(-t * 120.0))
                    val sub = sin(2.0 * PI * (32.0 + 95.0 * exp(-t * 5.0)) * t)
                    val white = rng.nextDouble(-1.0, 1.0)
                    lp += 0.08 * (white - lp)
                    (sub * 0.85 + lp * 0.65 * exp(-t * 3.5)) * env
                }
                BuiltInSfxPreset.POP -> {
                    val freq = 220.0 + 680.0 * exp(-t * 28.0)
                    val env = exp(-t * 22.0) * (1.0 - exp(-t * 240.0))
                    sin(2.0 * PI * freq * t) * env * 1.2
                }
                BuiltInSfxPreset.BELL_CHIME -> {
                    val env = exp(-t * 4.5) * (1.0 - exp(-t * 180.0))
                    val f1 = sin(2.0 * PI * 1046.5 * t) * 0.65
                    val f2 = sin(2.0 * PI * 1567.98 * t) * 0.35
                    val f3 = sin(2.0 * PI * 2093.0 * t) * 0.2 * exp(-t * 8.0)
                    (f1 + f2 + f3) * env
                }
                BuiltInSfxPreset.BASS_DROP -> {
                    val freq = 38.0 + 135.0 * exp(-t * 3.8)
                    val env = exp(-t * 2.5) * (1.0 - exp(-t * 90.0))
                    val sub = sin(2.0 * PI * freq * t)
                    val over = sin(4.0 * PI * freq * t) * 0.25
                    (sub + over) * env
                }
                BuiltInSfxPreset.CAMERA_SHUTTER -> {
                    val hit1 = if (t < 0.055) rng.nextDouble(-1.0, 1.0) * exp(-t * 80.0) else 0.0
                    val hit2 = if (t in 0.09..0.18) rng.nextDouble(-1.0, 1.0) * exp(-(t - 0.09) * 65.0) else 0.0
                    val clickTone = if (t in 0.09..0.16) sin(2.0 * PI * 1650.0 * t) * exp(-(t - 0.09) * 70.0) * 0.45 else 0.0
                    (hit1 + hit2) * 0.9 + clickTone
                }
                BuiltInSfxPreset.LIVE_ALERT -> {
                    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
                    val seg = (norm * notes.size).toInt().coerceIn(0, notes.lastIndex)
                    val localT = t - (seg * (preset.durationMs / 1000.0) / notes.size)
                    val env = exp(-localT * 8.0) * (1.0 - exp(-localT * 180.0))
                    sin(2.0 * PI * notes[seg] * t) * env * 0.9
                }
                BuiltInSfxPreset.VICTORY_FANFARE -> {
                    val env = exp(-t * 2.6) * (1.0 - exp(-t * 100.0))
                    val c4 = sin(2.0 * PI * 523.25 * t)
                    val e4 = sin(2.0 * PI * 659.25 * t)
                    val g4 = sin(2.0 * PI * 783.99 * t)
                    val c5 = sin(2.0 * PI * 1046.5 * t)
                    ((c4 + e4 + g4 + c5) * 0.28) * env
                }
                BuiltInSfxPreset.CROWD_APPLAUSE -> {
                    val env = sin(PI * norm).pow(0.75)
                    val clapPulse = 0.55 + 0.45 * sin(2.0 * PI * 11.5 * t + sin(2.0 * PI * 3.2 * t))
                    val white = rng.nextDouble(-1.0, 1.0)
                    lp += 0.22 * (white - lp)
                    (white - lp * 0.4) * env * clapPulse * 0.7
                }
                BuiltInSfxPreset.CHEER_CROWD -> {
                    val env = sin(PI * norm).pow(0.65)
                    val white = rng.nextDouble(-1.0, 1.0)
                    lp += 0.16 * (white - lp)
                    val swell = 0.65 + 0.35 * sin(2.0 * PI * 5.2 * t)
                    val cheerFormant = sin(2.0 * PI * (540.0 + 90.0 * sin(2.0 * PI * 3.5 * t)) * t) * 0.16
                    (lp * 0.9 + white * 0.25 + cheerFormant) * env * swell * 0.85
                }
                BuiltInSfxPreset.DRUM_RIMSHOT -> {
                    val ba = if (t < 0.22) sin(2.0 * PI * (120.0 * exp(-t * 10.0) + 55.0) * t) * exp(-t * 16.0) else 0.0
                    val dum = if (t in 0.20..0.44) {
                        val lt = t - 0.20
                        (sin(2.0 * PI * 185.0 * lt) * 0.6 + rng.nextDouble(-1.0, 1.0) * 0.5) * exp(-lt * 18.0)
                    } else 0.0
                    val tss = if (t >= 0.42) rng.nextDouble(-1.0, 1.0) * exp(-(t - 0.42) * 5.2) * 0.65 else 0.0
                    (ba + dum + tss) * 0.95
                }
                BuiltInSfxPreset.TV_STATIC -> {
                    val env = sin(PI * norm).pow(0.25)
                    val white = rng.nextDouble(-1.0, 1.0)
                    val hum = sin(2.0 * PI * 60.0 * t) * 0.15
                    (white * 0.65 + hum) * env
                }
                BuiltInSfxPreset.DIGITAL_GLITCH -> {
                    val step = (t * 28.0).toInt()
                    val bitMask = if (step % 3 == 0) 0.18 else 1.0
                    val freq = when (step % 5) {
                        0 -> 180.0
                        1 -> 920.0
                        2 -> 2400.0
                        3 -> 410.0
                        else -> 1350.0
                    }
                    val raw = if (sin(2.0 * PI * freq * t) > 0.0) 0.55 else -0.55
                    val burst = if (step % 4 == 2) rng.nextDouble(-0.7, 0.7) else raw
                    val env = (1.0 - (norm - 0.88).coerceAtLeast(0.0) * 8.0).coerceIn(0.0, 1.0)
                    burst * bitMask * env
                }
                BuiltInSfxPreset.VINYL_SCRATCH -> {
                    val env = sin(PI * norm).pow(0.45)
                    val wobble = sin(2.0 * PI * 4.5 * t)
                    val freq = 380.0 + 980.0 * wobble * wobble
                    val tone = sin(2.0 * PI * freq * t) * 0.55
                    val crackle = rng.nextDouble(-1.0, 1.0) * 0.22
                    (tone + crackle) * env
                }
                BuiltInSfxPreset.RADIO_INTERFERENCE -> {
                    val env = sin(PI * norm).pow(0.35)
                    val white = rng.nextDouble(-1.0, 1.0)
                    val whistle = sin(2.0 * PI * (1200.0 + 600.0 * sin(2.0 * PI * 2.8 * t)) * t) * 0.22
                    val chop = if (((t * 14.0).toInt()) % 2 == 0) 1.0 else 0.45
                    (white * 0.52 + whistle) * chop * env
                }
                BuiltInSfxPreset.CENSOR_BEEP -> {
                    val env = (1.0 - exp(-t * 250.0)) * (1.0 - exp(-(preset.durationMs / 1000.0 - t).coerceAtLeast(0.0) * 200.0))
                    sin(2.0 * PI * 1000.0 * t) * env * 0.72
                }
            }
            out[i] = (signal.coerceIn(-0.98, 0.98) * 28000.0).roundToInt().toShort()
        }
        return out
    }

    private fun synthesizeBgmLoop(preset: BuiltInBgmPreset): ShortArray {
        val totalSamples = ((preset.durationMs * SAMPLE_RATE) / 1000L).toInt()
        val out = ShortArray(totalSamples)
        val chords = when (preset) {
            BuiltInBgmPreset.LOFI_CHILL -> arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
                doubleArrayOf(220.00, 261.63, 329.63, 392.00), // Am7
                doubleArrayOf(174.61, 220.00, 261.63, 349.23), // Fmaj7
                doubleArrayOf(196.00, 246.94, 293.66, 392.00)  // G6
            )
            BuiltInBgmPreset.GAMING_SYNTH -> arrayOf(
                doubleArrayOf(146.83, 220.00, 293.66, 349.23),
                doubleArrayOf(130.81, 196.00, 261.63, 329.63),
                doubleArrayOf(116.54, 174.61, 233.08, 293.66),
                doubleArrayOf(130.81, 196.00, 261.63, 329.63)
            )
            BuiltInBgmPreset.VLOG_GROOVE -> arrayOf(
                doubleArrayOf(293.66, 369.99, 440.00, 587.33),
                doubleArrayOf(246.94, 293.66, 369.99, 493.88),
                doubleArrayOf(196.00, 246.94, 293.66, 392.00),
                doubleArrayOf(220.00, 277.18, 329.63, 440.00)
            )
        }

        val beatDur = 0.5 // 120 BPM
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val chordIdx = ((t / 2.0).toInt()).coerceIn(0, 3)
            val chord = chords[chordIdx]
            val beatPos = (t % beatDur) / beatDur

            val pad = chord.sumOf { f -> sin(2.0 * PI * f * t) } / chord.size
            val bassFreq = chord[0] * 0.5
            val bassPulse = exp(-beatPos * 4.5) * sin(2.0 * PI * bassFreq * t)

            val arpIdx = ((t / 0.25).toInt()) % chord.size
            val arpEnv = exp(-((t % 0.25) / 0.25) * 3.5)
            val arp = when (preset) {
                BuiltInBgmPreset.LOFI_CHILL -> sin(2.0 * PI * chord[arpIdx] * 1.5 * t) * arpEnv * 0.22
                BuiltInBgmPreset.GAMING_SYNTH -> sin(2.0 * PI * chord[arpIdx] * 2.0 * t) * arpEnv * 0.34
                BuiltInBgmPreset.VLOG_GROOVE -> sin(2.0 * PI * chord[arpIdx] * 2.0 * t) * arpEnv * 0.28
            }

            // Smooth loop boundary fade (25ms)
            val loopFade = when {
                i < 1100 -> i / 1100.0
                i > totalSamples - 1100 -> (totalSamples - i) / 1100.0
                else -> 1.0
            }

            val mixed = (pad * 0.42 + bassPulse * 0.38 + arp) * loopFade
            out[i] = (mixed.coerceIn(-0.95, 0.95) * 24000.0).roundToInt().toShort()
        }
        return out
    }

    private fun writeMonoWav(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // byte rate
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBuffer = ByteArrayOutputStream(dataSize)
        val bb = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            bb.clear()
            bb.putShort(s)
            pcmBuffer.write(bb.array())
        }

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmBuffer.toByteArray())
        }
    }
}
