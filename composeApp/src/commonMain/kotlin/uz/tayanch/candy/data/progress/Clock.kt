package uz.tayanch.candy.data.progress

/**
 * Wall-clock time, supplied by each platform. Lives and the daily reward are counted from it,
 * so they keep running while the app is closed. The user can change the clock: the rules that
 * use it never trust it to only move forward.
 */
interface Clock {

    /** Milliseconds since 1970-01-01T00:00Z. */
    fun nowMillis(): Long

    /** The device time zone's offset from UTC at [atMillis], for telling calendar days apart. */
    fun utcOffsetMillis(atMillis: Long): Long
}
