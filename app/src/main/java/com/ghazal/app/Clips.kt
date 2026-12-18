package com.ghazal.app

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import org.json.JSONObject

/**
 * The course's own voice. Every word and sentence in the course ships with a recorded clip
 * generated once with a neural voice, so the learner hears a natural voice offline and the
 * phone's robotic one is never used for course content. Anything not in the course (a word a
 * learner typed, a new sentence) still goes to the phone's voice until a clip exists for it.
 */
class Clips(private val ctx: Context) {

    private val index: Map<String, String>
    private var player: MediaPlayer? = null
    private var onEnd: (() -> Unit)? = null

    init {
        index = try {
            val raw = ctx.assets.open("audio/index.json").bufferedReader().use { it.readText() }
            val o = JSONObject(raw)
            val m = HashMap<String, String>(o.length() * 2)
            o.keys().forEach { k -> m[k] = o.getString(k) }
            m
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun has(text: String): Boolean = index.containsKey(text.trim())

    /** play the clip for this text; false when there is none (caller falls back) */
    fun play(text: String): Boolean {
        val file = index[text.trim()] ?: return false
        stop()
        return try {
            val fd = ctx.assets.openFd("audio/$file")
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            mp.setOnCompletionListener {
                onEnd?.invoke()
                stop()
            }
            mp.prepare()
            mp.start()
            player = mp
            fd.close()
            true
        } catch (e: Exception) {
            stop()
            false
        }
    }

    fun stop() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }

    fun shutdown() = stop()

    fun count(): Int = index.size
}
