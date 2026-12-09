package com.parsludo.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class Sfx { ROLL, STEP, CAPTURE, HOME, WIN, LOSE_TURN }

/**
 * Tiny synthesizer: every effect is generated as PCM at startup, so the APK
 * ships no audio files and there are no licensing questions. Each effect keeps
 * one static AudioTrack that is rewound before replaying.
 */
class SoundFx(context: Context) {
    private val tracks = HashMap<Sfx, AudioTrack>()
    var enabled: Boolean = true

    fun play(sfx: Sfx) {
        if (!enabled) return
        val track = tracks[sfx]
            ?: runCatching { build(sfx) }.getOrNull()?.also { tracks[sfx] = it }
            ?: return
        runCatching {
            if (track.playState != AudioTrack.PLAYSTATE_STOPPED) track.stop()
            track.setPlaybackHeadPosition(0)
            track.play()
        }
    }

    fun release() {
        tracks.values.forEach { runCatching { it.release() } }
        tracks.clear()
    }

    private fun build(sfx: Sfx): AudioTrack {
        val samples = synth(sfx)
        val bytes = ByteArray(samples.size * 2)
        samples.forEachIndexed { index, sample ->
            val value = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE * 0.55f).toInt()
            bytes[index * 2] = (value and 0xFF).toByte()
            bytes[index * 2 + 1] = ((value shr 8) and 0xFF).toByte()
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bytes.size)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(bytes, 0, bytes.size)
        return track
    }

    private fun synth(sfx: Sfx): FloatArray = when (sfx) {
        Sfx.ROLL -> noiseBurst(0.24f, 0.85f)
        Sfx.STEP -> tone(0.06f, 1050f, 0.45f, decay = 26f)
        Sfx.CAPTURE -> sweep(0.3f, 820f, 180f, 0.6f)
        Sfx.HOME -> arpeggio(floatArrayOf(660f, 880f, 1100f), 0.085f, 0.45f)
        Sfx.WIN -> arpeggio(floatArrayOf(523f, 659f, 784f, 1047f), 0.14f, 0.5f)
        Sfx.LOSE_TURN -> sweep(0.34f, 420f, 170f, 0.4f)
    }

    private fun tone(duration: Float, freq: Float, gain: Float, decay: Float): FloatArray {
        val count = (duration * SAMPLE_RATE).toInt()
        return FloatArray(count) { i ->
            val t = i.toFloat() / count
            val envelope = exp(-decay * t) * (1f - t * 0.15f)
            sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat() * envelope * gain
        }
    }

    private fun noiseBurst(duration: Float, gain: Float): FloatArray {
        val count = (duration * SAMPLE_RATE).toInt()
        val random = Random(7)
        var filtered = 0f
        return FloatArray(count) { i ->
            val t = i.toFloat() / count
            val white = random.nextFloat() * 2f - 1f
            filtered = filtered * 0.62f + white * 0.38f
            filtered * exp(-7f * t) * gain
        }
    }

    private fun sweep(duration: Float, from: Float, to: Float, gain: Float): FloatArray {
        val count = (duration * SAMPLE_RATE).toInt()
        var phase = 0.0
        return FloatArray(count) { i ->
            val t = i.toFloat() / count
            val freq = from + (to - from) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val envelope = sin(PI * t).toFloat()
            sin(phase).toFloat() * envelope * gain
        }
    }

    private fun arpeggio(notes: FloatArray, noteDuration: Float, gain: Float): FloatArray {
        val perNote = (noteDuration * SAMPLE_RATE).toInt()
        val out = FloatArray(perNote * notes.size)
        notes.forEachIndexed { noteIndex, freq ->
            for (i in 0 until perNote) {
                val t = i.toFloat() / perNote
                val envelope = sin(PI * t).toFloat() * exp(-1.6f * t)
                val sample = sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat() * envelope
                out[noteIndex * perNote + i] = sample * gain
            }
        }
        return out
    }

    private companion object {
        const val SAMPLE_RATE = 22050
    }
}
