package com.ghazal.app

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File
import java.io.RandomAccessFile

/**
 * Records the learner's own voice so he can hear himself next to the correct model.
 * Plain wav in the cache, nothing uploaded, deleted when the drill closes.
 */
class Recorder(private val ctx: Context) {

    private var record: AudioRecord? = null
    private var worker: Thread? = null
    private var file: File? = null
    private var running = false

    var onLevel: ((Float) -> Unit)? = null

    val rate = 16000

    fun start(): Boolean {
        stop()
        val minBuf = AudioRecord.getMinBufferSize(
            rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return false
        val bufSize = maxOf(minBuf * 2, 8192)
        val r = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, bufSize)
        } catch (e: Exception) {
            return false
        }
        if (r.state != AudioRecord.STATE_INITIALIZED) {
            r.release()
            return false
        }
        val f = File(ctx.cacheDir, "take.wav")
        file = f
        running = true
        try {
            r.startRecording()
        } catch (e: Exception) {
            r.release()
            running = false
            return false
        }
        record = r
        worker = Thread {
            val out = RandomAccessFile(f, "rw")
            out.setLength(0)
            out.write(ByteArray(44))  // header written on stop
            val buf = ShortArray(bufSize / 2)
            var written = 0L
            try {
                while (running) {
                    val n = r.read(buf, 0, buf.size)
                    if (n <= 0) continue
                    val bytes = ByteArray(n * 2)
                    var peak = 0
                    for (i in 0 until n) {
                        val v = buf[i]
                        val a = if (v < 0) -v.toInt() else v.toInt()
                        if (a > peak) peak = a
                        bytes[i * 2] = (v.toInt() and 0xFF).toByte()
                        bytes[i * 2 + 1] = ((v.toInt() shr 8) and 0xFF).toByte()
                    }
                    out.write(bytes)
                    written += n * 2
                    onLevel?.invoke(peak / 32768f)
                }
            } catch (e: Exception) {
                // stop() or the system took the mic: keep what was recorded
            } finally {
                try {
                    out.seek(0)
                    out.write(wavHeader(written))
                    out.close()
                } catch (e: Exception) {
                }
            }
        }.also { it.start() }
        return true
    }

    fun stop(): File? {
        running = false
        try {
            record?.stop()
        } catch (e: Exception) {
        }
        try {
            record?.release()
        } catch (e: Exception) {
        }
        record = null
        worker?.let {
            try {
                it.join(600)
            } catch (e: Exception) {
            }
        }
        worker = null
        val f = file
        file = null
        return if (f != null && f.length() > 2000) f else null
    }

    fun cancel() {
        val f = stop()
        try {
            f?.delete()
        } catch (e: Exception) {
        }
    }

    private fun wavHeader(dataLen: Long): ByteArray {
        val total = dataLen + 36
        val h = ByteArray(44)
        fun putStr(off: Int, s: String) {
            s.toByteArray(Charsets.US_ASCII).copyInto(h, off)
        }
        fun putInt(off: Int, v: Long) {
            h[off] = (v and 0xFF).toByte()
            h[off + 1] = ((v shr 8) and 0xFF).toByte()
            h[off + 2] = ((v shr 16) and 0xFF).toByte()
            h[off + 3] = ((v shr 24) and 0xFF).toByte()
        }
        putStr(0, "RIFF")
        putInt(4, total)
        putStr(8, "WAVE")
        putStr(12, "fmt ")
        putInt(16, 16)
        h[20] = 1              // pcm
        h[22] = 1              // mono
        putInt(24, rate.toLong())
        putInt(28, rate.toLong() * 2)
        h[32] = 2
        h[34] = 16
        putStr(36, "data")
        putInt(40, dataLen)
        return h
    }
}
