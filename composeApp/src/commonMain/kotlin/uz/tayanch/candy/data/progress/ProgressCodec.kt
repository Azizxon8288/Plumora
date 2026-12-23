package uz.tayanch.candy.data.progress

import kotlinx.serialization.json.Json

/**
 * Turns [PlayerProgress] into stored text and back. Reading never fails: missing, damaged or
 * unreadable text gives a fresh progress, and readable text is brought back into range.
 */
object ProgressCodec {

    // Keys a newer app version may add are skipped, so a downgrade keeps what it understands.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(progress: PlayerProgress): String = json.encodeToString(PlayerProgress.serializer(), progress)

    fun decode(text: String?): PlayerProgress {
        if (text == null) return PlayerProgress()
        val stored = try {
            json.decodeFromString(PlayerProgress.serializer(), text)
        } catch (e: IllegalArgumentException) {
            // SerializationException is one: the text is damaged or not progress at all.
            return PlayerProgress()
        }
        return migrate(stored).sanitized()
    }

    /**
     * Version 1 is the first stored shape. Version 2 added the restored garden pieces; older
     * progress reads them as none restored, so pieces whose chapter already has the stars are
     * celebrated, with their coins, on the next visit to the map. Later versions add their
     * steps here.
     */
    private fun migrate(stored: PlayerProgress): PlayerProgress = stored
}
