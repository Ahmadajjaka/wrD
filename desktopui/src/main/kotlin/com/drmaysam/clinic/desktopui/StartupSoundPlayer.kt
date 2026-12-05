package com.drmaysam.clinic.desktopui

import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.BooleanControl
import javax.sound.sampled.Clip
import javax.sound.sampled.FloatControl
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Plays the embedded offline startup audio chime using Java Sound (javax.sound.sampled).
 * Never touches the network and degrades gracefully on headless/silent systems.
 */
class StartupSoundPlayer(initialMuted: Boolean = false) {
    @Volatile
    private var muted: Boolean = initialMuted

    @Volatile
    private var started: Boolean = false

    @Volatile
    private var clip: Clip? = null

    fun isMuted(): Boolean = muted

    fun playOnce() {
        if (started || muted) return
        started = true
        val worker = Thread({
            runCatching {
                val stream = StartupSoundPlayer::class.java.getResourceAsStream("/audio/startup_chime.wav")
                val audioInput = if (stream != null) {
                    AudioSystem.getAudioInputStream(BufferedInputStream(stream))
                } else {
                    AudioSystem.getAudioInputStream(ByteArrayInputStream(synthesizeFallbackWav()))
                }
                audioInput.use { ais ->
                    val audioClip = AudioSystem.getClip()
                    audioClip.open(ais)
                    applyMuteToClip(audioClip, muted)
                    clip = audioClip
                    if (!muted) {
                        audioClip.start()
                    }
                }
            }
        }, "dr-maysam-startup-audio")
        worker.isDaemon = true
        worker.start()
    }

    fun setMuted(mute: Boolean) {
        muted = mute
        runCatching {
            val activeClip = clip ?: return
            applyMuteToClip(activeClip, mute)
            if (mute) {
                if (activeClip.isRunning) activeClip.stop()
            } else if (!started) {
                started = true
                if (!activeClip.isRunning) activeClip.start()
            } else if (activeClip.microsecondPosition < activeClip.microsecondLength && !activeClip.isRunning) {
                activeClip.start()
            }
        }
    }

    fun stop() {
        runCatching {
            clip?.let { c ->
                if (c.isRunning) c.stop()
                c.close()
            }
            clip = null
        }
    }

    private fun applyMuteToClip(audioClip: Clip, mute: Boolean) {
        runCatching {
            if (audioClip.isControlSupported(BooleanControl.Type.MUTE)) {
                (audioClip.getControl(BooleanControl.Type.MUTE) as BooleanControl).value = mute
            } else if (audioClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                val gain = audioClip.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                gain.value = if (mute) gain.minimum else -3.0f.coerceIn(gain.minimum, gain.maximum)
            }
        }
    }

    private fun synthesizeFallbackWav(): ByteArray {
        val sampleRate = 22050
        val frames = sampleRate * 3
        val baos = ByteArrayOutputStream(44 + frames * 2)
        DataOutputStream(baos).use { dos ->
            fun writeShortLE(v: Int) {
                dos.writeByte(v and 0xFF)
                dos.writeByte((v ushr 8) and 0xFF)
            }
            fun writeIntLE(v: Int) {
                dos.writeByte(v and 0xFF)
                dos.writeByte((v ushr 8) and 0xFF)
                dos.writeByte((v ushr 16) and 0xFF)
                dos.writeByte((v ushr 24) and 0xFF)
            }
            dos.writeBytes("RIFF")
            writeIntLE(36 + frames * 2)
            dos.writeBytes("WAVEfmt ")
            writeIntLE(16)
            writeShortLE(1)
            writeShortLE(1)
            writeIntLE(sampleRate)
            writeIntLE(sampleRate * 2)
            writeShortLE(2)
            writeShortLE(16)
            dos.writeBytes("data")
            writeIntLE(frames * 2)
            for (i in 0 until frames) {
                val t = i.toDouble() / sampleRate
                val env = (t / 0.25).coerceIn(0.0, 1.0) * (1.0 - ((t - 2.4) / 0.6).coerceIn(0.0, 1.0))
                val s = env * tanh(
                    0.22 * sin(2.0 * PI * 293.66 * t) +
                        0.18 * sin(2.0 * PI * 440.0 * (t - 0.8).coerceAtLeast(0.0)) * exp(-(t - 0.8).coerceAtLeast(0.0) * 1.5)
                )
                writeShortLE((s * 16000.0).toInt().coerceIn(-32768, 32767))
            }
        }
        return baos.toByteArray()
    }
}
