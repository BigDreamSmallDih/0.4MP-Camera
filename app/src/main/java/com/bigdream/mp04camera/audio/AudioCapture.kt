package com.bigdream.mp04camera.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import java.io.File
import java.nio.ByteOrder

/** Records the microphone into an AAC .m4a file, optionally through [ProklamasiEffect]. */
class AudioCapture(private val mode: AudioMode, private val output: File) {

    @Volatile
    private var running = false
    private var thread: Thread? = null

    fun start() {
        running = true
        thread = Thread({ runCatching { record() } }, "audio-capture").also { it.start() }
    }

    /** Blocks until the file is finalized. */
    fun stop() {
        running = false
        thread?.join(STOP_TIMEOUT_MS)
    }

    @SuppressLint("MissingPermission")
    private fun record() {
        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
        )
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC, SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuffer * 2,
        )
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 64_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val muxer = MediaMuxer(output.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val effect = if (mode == AudioMode.PROKLAMASI) ProklamasiEffect(SAMPLE_RATE) else null
        val pcm = ShortArray(CHUNK_SAMPLES)
        val info = MediaCodec.BufferInfo()
        var track = -1
        var muxerStarted = false
        var samples = 0L
        var inputDone = false
        var outputDone = false

        try {
            recorder.startRecording()
            while (!outputDone) {
                if (!inputDone) {
                    val index = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (index >= 0) {
                        val pts = samples * 1_000_000L / SAMPLE_RATE
                        if (!running) {
                            codec.queueInputBuffer(index, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val read = recorder.read(pcm, 0, pcm.size)
                            if (read > 0) {
                                effect?.process(pcm, read)
                                val buffer = codec.getInputBuffer(index)!!
                                buffer.clear()
                                buffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcm, 0, read)
                                codec.queueInputBuffer(index, 0, read * 2, pts, 0)
                                samples += read
                            } else {
                                codec.queueInputBuffer(index, 0, 0, pts, 0)
                            }
                        }
                    }
                }

                val out = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        track = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    out >= 0 -> {
                        val encoded = codec.getOutputBuffer(out)!!
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && muxerStarted) {
                            encoded.position(info.offset)
                            encoded.limit(info.offset + info.size)
                            muxer.writeSampleData(track, encoded, info)
                        }
                        codec.releaseOutputBuffer(out, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    }
                }
            }
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
            runCatching { codec.stop() }
            codec.release()
            if (muxerStarted) runCatching { muxer.stop() }
            muxer.release()
        }
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val CHUNK_SAMPLES = 2_048
        const val TIMEOUT_US = 10_000L
        const val STOP_TIMEOUT_MS = 4_000L
    }
}
