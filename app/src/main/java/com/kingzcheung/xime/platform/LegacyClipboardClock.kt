package com.kingzcheung.xime.platform

/** A passive read cannot establish when an old copy was made, especially after process death. */
internal class LegacyClipboardClock {
    private var digest: ByteArray? = null
    private var time = 0L

    fun timestamp(valueDigest: ByteArray, newCopy: Boolean, now: Long): Long {
        if (digest?.contentEquals(valueDigest) == true) return time
        if (!newCopy) return 0L
        digest = valueDigest
        time = maxOf(now, time + 1)
        return time
    }
}
