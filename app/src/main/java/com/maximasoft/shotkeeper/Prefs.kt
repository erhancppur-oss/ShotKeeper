package com.maximasoft.shotkeeper

import android.content.Context
import androidx.core.content.edit

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    var notifyNew: Boolean
        get() = sp.getBoolean("notify_new", true)
        set(v) = sp.edit { putBoolean("notify_new", v) }

    /** Trash (recoverable for 30 days) instead of deleting at once. */
    var useTrash: Boolean
        get() = sp.getBoolean("use_trash", true)
        set(v) = sp.edit { putBoolean("use_trash", v) }

    /** MediaStore DATE_ADDED (seconds) of the newest screenshot we already handled. */
    var lastSeenAddedSec: Long
        get() = sp.getLong("last_seen_added", 0)
        set(v) = sp.edit { putLong("last_seen_added", v) }

    var lastExpiryCheck: Long
        get() = sp.getLong("last_expiry_check", 0)
        set(v) = sp.edit { putLong("last_expiry_check", v) }
}
