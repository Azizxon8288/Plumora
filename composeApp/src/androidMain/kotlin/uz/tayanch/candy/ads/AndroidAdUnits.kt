package uz.tayanch.candy.ads

/** The ad unit IDs of the build: Google's test IDs in debug builds, the real ones in release builds. */
data class AndroidAdUnits(
    val banner: String,
    val interstitial: String,
    val rewarded: String,
)
