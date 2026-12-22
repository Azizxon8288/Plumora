package uz.tayanch.candy.ui.components

/** [millis] as minutes and seconds, "mm:ss" (hours first when needed); digits only. */
fun formatCountdown(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0) + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    val hours = totalSeconds / SECONDS_PER_HOUR
    val minutes = totalSeconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    val clock = "${twoDigits(minutes)}:${twoDigits(seconds)}"
    return if (hours > 0) "$hours:$clock" else clock
}

private fun twoDigits(value: Long): String = value.toString().padStart(2, '0')

private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L
