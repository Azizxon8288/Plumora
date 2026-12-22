package uz.tayanch.candy.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri

/**
 * Effects through SoundPool, which decodes them once and starts them without delay; the
 * looping music through MediaPlayer. Sound files are read straight from the app's assets,
 * where the resource URIs point.
 */
class AndroidAudioPlayer(context: Context) : AudioPlayer {

    private val assets = context.applicationContext.assets
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(AudioConfig.MAX_EFFECT_STREAMS)
        .setAudioAttributes(attributes(AudioAttributes.CONTENT_TYPE_SONIFICATION))
        .build()
    private val soundIds = HashMap<Int, Int>()

    // The streams started last, so they can be stopped; a ring as long as the stream limit.
    private val streams = IntArray(AudioConfig.MAX_EFFECT_STREAMS)
    private var nextStream = 0
    private var music: MediaPlayer? = null

    override fun loadEffect(sound: Int, uri: String, voices: Int) {
        // SoundPool plays several copies of one sound by itself, up to its stream limit.
        openAsset(uri).use { file -> soundIds[sound] = soundPool.load(file, LOAD_PRIORITY) }
    }

    override fun playEffect(sound: Int) {
        val id = soundIds[sound] ?: return
        val stream = soundPool.play(id, FULL_VOLUME, FULL_VOLUME, PLAY_PRIORITY, NO_LOOP, NORMAL_RATE)
        // 0 means it did not start (still loading); there is nothing to stop later.
        if (stream == 0) return
        streams[nextStream] = stream
        nextStream = (nextStream + 1) % streams.size
    }

    override fun stopEffects() {
        for (index in streams.indices) {
            if (streams[index] != 0) soundPool.stop(streams[index])
            streams[index] = 0
        }
    }

    override fun loadMusic(uri: String, volume: Float) {
        music?.release()
        music = MediaPlayer().apply {
            setAudioAttributes(attributes(AudioAttributes.CONTENT_TYPE_MUSIC))
            openAsset(uri).use { file -> setDataSource(file.fileDescriptor, file.startOffset, file.length) }
            isLooping = true
            setVolume(volume, volume)
            prepare()
        }
    }

    override fun playMusic() {
        music?.takeUnless { it.isPlaying }?.start()
    }

    override fun pauseMusic() {
        music?.takeIf { it.isPlaying }?.pause()
    }

    /** The asset behind a `file:///android_asset/...` URI. Sound files are stored uncompressed. */
    private fun openAsset(uri: String): AssetFileDescriptor {
        val path = requireNotNull(Uri.parse(uri).path) { "not a file URI: $uri" }.removePrefix(ASSET_ROOT)
        return assets.openFd(path)
    }

    private fun attributes(contentType: Int): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(contentType)
        .build()

    private companion object {
        const val ASSET_ROOT = "/android_asset/"
        const val LOAD_PRIORITY = 1
        const val PLAY_PRIORITY = 1
        const val NO_LOOP = 0
        const val FULL_VOLUME = 1f
        const val NORMAL_RATE = 1f
    }
}
