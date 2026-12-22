package uz.tayanch.candy.data.progress

import java.util.TimeZone

class AndroidClock : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun utcOffsetMillis(atMillis: Long): Long = TimeZone.getDefault().getOffset(atMillis).toLong()
}
