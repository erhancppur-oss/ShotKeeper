package com.maximasoft.shotkeeper.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.maximasoft.shotkeeper.App
import com.maximasoft.shotkeeper.ui.Perms

/**
 * Every 12 hours: forget screenshots deleted elsewhere and tell the user when timers ran out.
 * Scoped Storage does not let an app delete SystemUI's screenshots silently, so the actual
 * delete happens in the app with one system confirmation for the whole batch.
 */
class ExpiryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = App.of(applicationContext)
        if (!Perms.canRead(app)) return Result.success()
        app.repo.syncAll()
        val now = System.currentTimeMillis()
        val newlyExpired = app.repo.dao.countExpiredBetween(app.prefs.lastExpiryCheck, now)
        app.prefs.lastExpiryCheck = now
        if (newlyExpired > 0) Notifier.showExpired(app, app.repo.dao.binCountNow(now))
        return Result.success()
    }
}
