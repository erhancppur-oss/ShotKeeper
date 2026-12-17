package com.maximasoft.shotkeeper.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.maximasoft.shotkeeper.App
import com.maximasoft.shotkeeper.ui.Perms

/** A new image appeared: if it is a screenshot, read it and ask how long to keep it. */
class NewShotWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = App.of(applicationContext)
        try {
            if (!Perms.canRead(app)) return Result.success()
            val fresh = app.repo.syncNew()
            if (fresh.isEmpty()) return Result.success()
            fresh.forEach { app.repo.ocrOne(it) } // a few hundred ms per screenshot
            if (app.prefs.notifyNew) {
                val updated = app.repo.dao.getMany(fresh.map { it.mediaId })
                Notifier.showNewShots(app, updated)
            }
            return Result.success()
        } finally {
            // Wait for the next change. Runs after this work ends, so it never cancels itself.
            Work.enqueueObserver(app, ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
    }
}
