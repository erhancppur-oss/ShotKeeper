package com.maximasoft.shotkeeper.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.maximasoft.shotkeeper.App
import com.maximasoft.shotkeeper.ui.Perms

/** Reads the text of every screenshot that has not been read yet. */
class IndexWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = App.of(applicationContext)
        if (!Perms.canRead(app)) return Result.success()
        app.repo.syncAll()
        val started = System.currentTimeMillis()
        while (!isStopped) {
            val left = app.repo.ocrPending()
            if (left == -1) return Result.retry() // OCR model still downloading
            if (left == 0) return Result.success()
            // WorkManager stops a worker after 10 minutes: hand over to a fresh run in time.
            if (System.currentTimeMillis() - started > 8 * 60_000) return Result.retry()
        }
        return Result.retry()
    }
}
