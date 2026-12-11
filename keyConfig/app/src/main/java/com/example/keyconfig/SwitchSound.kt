package com.example.keyconfig

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SwitchSound {
    private const val RATE = 44100

    fun synthesize(spec: SwitchSpec): ShortArray {
        val n = (RATE * 0.14f).toInt()
        val pcm = ShortArray(n)
        val rnd = java.util.Random(spec.hashCode().toLong())
        val thock = spec.thock()
        val clack = spec.clack()
        val scratch = 1f - spec.smoothness()
        val lowHz = 120f + 180f * (1f - thock) + spec.springWeight
        val clicky = spec.type == SwitchType.CLICKY
        val tactile = spec.type == SwitchType.TACTILE
        var lowPass = 0f
        for (i in 0 until n) {
            val t = i / RATE.toFloat()
            val noise = rnd.nextFloat() * 2f - 1f
            lowPass += 0.22f * (noise - lowPass)
            val body = thock * 0.9f * sin(2.0 * PI * lowHz * t).toFloat() * exp(-t * 38f)
            val bright = clack * 0.65f * (noise - lowPass) * exp(-t * 150f)
            val woody = 0.35f * lowPass * exp(-t * 55f)
            val rub = scratch * 0.12f * noise * exp(-t * 90f)
            var sample = body + bright + woody + rub
            if (clicky) {
                val tc = t - 0.003f
                if (tc > 0f) sample += 0.75f * sin(2.0 * PI * 4300.0 * tc).toFloat() * exp(-tc * 700f)
            }
            if (tactile) {
                val tb = t - 0.002f
                if (tb > 0f) sample += 0.25f * sin(2.0 * PI * 900.0 * tb).toFloat() * exp(-tb * 400f)
            }
            pcm[i] = (sample.coerceIn(-1f, 1f) * 0.85f * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    suspend fun play(spec: SwitchSpec) = withContext(Dispatchers.Default) {
        val pcm = synthesize(spec)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return@withContext
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            delay(260)
        } finally {
            track.release()
        }
    }
}
