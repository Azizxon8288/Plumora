package uz.tayanch.candy.data.progress

import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

class IosClock : Clock {
    override fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * MILLIS_PER_SECOND).toLong()

    override fun utcOffsetMillis(atMillis: Long): Long {
        val date = NSDate.dateWithTimeIntervalSince1970(atMillis / MILLIS_PER_SECOND)
        return NSTimeZone.localTimeZone.secondsFromGMTForDate(date) * MILLIS_PER_SECOND.toLong()
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000.0
    }
}
