package com.hasifofficial.hidayah.core.mushaf

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.hasifofficial.hidayah.core.networking.SurahServiceable

/** Where the Mushaf finds each ayah's recitation: the same audio List mode plays, from the reciter chosen there. */
fun interface MushafRecitationSource {
    /** Each ayah of the surah's audio, by ayah number. */
    suspend fun audioUrls(surah: Int, recitationId: String): Map<Int, String>
}

class SurahRecitationSource(private val service: SurahServiceable) : MushafRecitationSource {
    override suspend fun audioUrls(surah: Int, recitationId: String): Map<Int, String> {
        val response = service.getSurahRecitation(surah, recitationId)
        return response.data?.firstOrNull()?.ayahs.orEmpty()
            .mapNotNull { ayah ->
                val number = ayah.numberInSurah ?: return@mapNotNull null
                val url = ayah.audio ?: return@mapNotNull null
                number to url
            }
            .distinctBy { it.first }
            .toMap()
    }
}

/** Plays one ayah's audio at a time. Main thread only. */
interface MushafAudioPlaying {
    /** Plays [url] from the start, calling [onFinish] when it ends and [onError] if it can't play. */
    fun play(url: String, onFinish: () -> Unit, onError: () -> Unit)
    fun pause()
    fun resume()
    fun stop()
}

class MushafAudioPlayer : MushafAudioPlaying {
    private var player: MediaPlayer? = null
    /** Whether the current ayah is still loading, so a pause waits for it. */
    private var isPreparing = false
    private var pausedWhilePreparing = false

    override fun play(url: String, onFinish: () -> Unit, onError: () -> Unit) {
        stop()
        val mediaPlayer = MediaPlayer()
        player = mediaPlayer
        isPreparing = true
        pausedWhilePreparing = false
        try {
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            mediaPlayer.setDataSource(url)
            mediaPlayer.setOnPreparedListener {
                if (player !== it) return@setOnPreparedListener
                isPreparing = false
                if (!pausedWhilePreparing) it.start()
            }
            mediaPlayer.setOnCompletionListener {
                if (player === it) onFinish()
            }
            mediaPlayer.setOnErrorListener { mp, what, extra ->
                Log.w(TAG, "Recitation failed ($what, $extra)")
                if (player === mp) {
                    stop()
                    onError()
                }
                true
            }
            mediaPlayer.prepareAsync()
        } catch (e: Exception) {
            Log.w(TAG, "Recitation could not start", e)
            stop()
            onError()
        }
    }

    override fun pause() {
        if (isPreparing) pausedWhilePreparing = true else player?.takeIf { it.isPlaying }?.pause()
    }

    override fun resume() {
        if (isPreparing) pausedWhilePreparing = false else player?.start()
    }

    override fun stop() {
        player?.let {
            it.setOnPreparedListener(null)
            it.setOnCompletionListener(null)
            it.setOnErrorListener(null)
            runCatching { it.stop() }
            it.release()
        }
        player = null
        isPreparing = false
        pausedWhilePreparing = false
    }

    private companion object {
        const val TAG = "MushafAudioPlayer"
    }
}
