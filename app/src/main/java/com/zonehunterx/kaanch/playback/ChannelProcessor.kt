package com.zonehunterx.kaanch.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Applies ReplayGain gain, stereo balance and mono downmix in one pass.
 * Always active for PCM so gain changes take effect without rebuilding the sink.
 */
@UnstableApi
class ChannelProcessor : BaseAudioProcessor() {
    @Volatile var gain: Float = 1f
    @Volatile var balance: Float = 0f
    @Volatile var mono: Boolean = false

    private var inputChannels: Int = 2
    private var outputChannels: Int = 2
    private var bytesPerSample: Int = 2

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val encoding = inputAudioFormat.encoding
        bytesPerSample = when (encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_FLOAT -> 4
            else -> return AudioFormat.NOT_SET
        }
        inputChannels = inputAudioFormat.channelCount.coerceAtLeast(1)
        outputChannels = if (mono && inputChannels > 1) 1 else inputChannels
        if (inputChannels <= 0) return AudioFormat.NOT_SET
        return AudioFormat(inputAudioFormat.sampleRate, outputChannels, encoding)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val input = inputBuffer.duplicate().order(ByteOrder.nativeOrder())
        val frames = input.remaining() / (inputChannels * bytesPerSample)
        if (frames <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }
        val out = replaceOutputBuffer(frames * outputChannels * bytesPerSample).order(ByteOrder.nativeOrder())
        val g = gain.coerceIn(0f, 4f)
        val bal = balance.coerceIn(-1f, 1f)
        val leftGain = if (bal <= 0f) g else g * (1f - bal)
        val rightGain = if (bal >= 0f) g else g * (1f + bal)
        var tmp = FloatArray(inputChannels)
        for (f in 0 until frames) {
            for (c in 0 until inputChannels) tmp[c] = readSample(input, bytesPerSample)
            if (mono && inputChannels > 1) {
                var sum = 0f
                for (c in 0 until inputChannels) sum += tmp[c]
                writeSample(out, sum / inputChannels * g, bytesPerSample)
            } else {
                for (c in 0 until inputChannels) {
                    val chGain = when {
                        inputChannels == 1 -> g
                        c == 0 -> leftGain
                        c == 1 -> rightGain
                        else -> g
                    }
                    writeSample(out, tmp[c] * chGain, bytesPerSample)
                }
            }
        }
        out.flip()
        inputBuffer.position(inputBuffer.limit())
    }

    private fun readSample(buffer: ByteBuffer, bytes: Int): Float =
        if (bytes == 2) buffer.short.toFloat() / 32768f else buffer.float

    private fun writeSample(buffer: ByteBuffer, value: Float, bytes: Int) {
        val clamped = value.coerceIn(-1f, 1f)
        if (bytes == 2) buffer.putShort((clamped * 32767f).toInt().toShort())
        else buffer.putFloat(clamped)
    }
}
