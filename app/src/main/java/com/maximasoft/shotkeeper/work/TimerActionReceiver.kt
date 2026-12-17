package com.maximasoft.shotkeeper.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.maximasoft.shotkeeper.App
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** "1 day / 7 days / 30 days" buttons of the new-screenshot notification. */
class TimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ids = intent.getLongArrayExtra(EXTRA_IDS) ?: return
        val days = intent.getIntExtra(EXTRA_DAYS, 0).takeIf { it > 0 }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                App.of(context).repo.setTimer(ids.toList(), days)
                NotificationManagerCompat.from(context).cancel(Notifier.ID_NEW)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_IDS = "ids"
        const val EXTRA_DAYS = "days"
    }
}
