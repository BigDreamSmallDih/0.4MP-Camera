package com.bigdream.mp04camera.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

object Mp4Mux {

    /** Combines the first video track of [video] and the first audio track of [audio] into [output]. */
    fun merge(video: File, audio: File, output: File) {
        val muxer = MediaMuxer(output.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val videoSource = Source.open(video, "video/")
        val audioSource = Source.open(audio, "audio/")
        try {
            val videoTrack = muxer.addTrack(videoSource.format)
            val audioTrack = muxer.addTrack(audioSource.format)
            muxer.start()
            copy(videoSource.extractor, muxer, videoTrack)
            copy(audioSource.extractor, muxer, audioTrack)
            muxer.stop()
        } finally {
            videoSource.extractor.release()
            audioSource.extractor.release()
            muxer.release()
        }
    }

    private class Source(val extractor: MediaExtractor, val format: android.media.MediaFormat) {
        companion object {
            fun open(file: File, mimePrefix: String): Source {
                val extractor = MediaExtractor()
                extractor.setDataSource(file.path)
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    if (format.getString(android.media.MediaFormat.KEY_MIME)?.startsWith(mimePrefix) == true) {
                        extractor.selectTrack(i)
                        return Source(extractor, format)
                    }
                }
                extractor.release()
                error("No $mimePrefix track in ${file.name}")
            }
        }
    }

    private fun copy(extractor: MediaExtractor, muxer: MediaMuxer, track: Int) {
        val buffer = ByteBuffer.allocate(BUFFER_BYTES)
        val info = MediaCodec.BufferInfo()
        while (true) {
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            val sync = extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
            info.set(0, size, extractor.sampleTime, if (sync) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
            muxer.writeSampleData(track, buffer, info)
            extractor.advance()
        }
    }

    private const val BUFFER_BYTES = 1 shl 20
}
