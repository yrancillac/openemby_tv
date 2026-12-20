package com.xxxx.emby_tv.data.local

/**
 * Fork: quality chosen from the player menu for the item being watched.
 * Applies to that item only (not saved in the settings).
 *  -1 = original (direct play), 0 = server conversion at original quality, >0 = max Mbps
 */
object PlaybackQualityOverride {
    @Volatile var mediaId: String? = null
    @Volatile var value: Int = -1

    fun mbpsFor(mediaId: String): Int? =
        if (this.mediaId == mediaId && value > 0) value else null

    fun valueFor(mediaId: String): Int = if (this.mediaId == mediaId) value else -1
}
