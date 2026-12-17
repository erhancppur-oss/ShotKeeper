package com.maximasoft.shotkeeper.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.maximasoft.shotkeeper.data.ScreenshotSource
import java.time.Duration
import java.util.concurrent.TimeUnit

/** All background work is scheduled here. No foreground service, no exact alarms. */
object Work {
    private const val OBSERVER = "new_screenshot_observer"
    private const val INDEX = "ocr_backlog"
    private const val EXPIRY = "expiry_check"

    fun scheduleAll(context: Context) {
        enqueueObserver(context, ExistingWorkPolicy.KEEP)
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            EXPIRY,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ExpiryWorker>(12, TimeUnit.HOURS).build(),
        )
        startIndex(context, ExistingWorkPolicy.KEEP)
    }

    /**
     * Waits for any change in MediaStore images (JobScheduler content trigger = a system-side
     * ContentObserver that also fires while the app is closed). A content-trigger job runs once,
     * so NewShotWorker queues the next one behind itself (APPEND_OR_REPLACE).
     */
    fun enqueueObserver(context: Context, policy: ExistingWorkPolicy) {
        val constraints = Constraints.Builder()
            .addContentUriTrigger(ScreenshotSource.collection, true)
            .setTriggerContentUpdateDelay(Duration.ofSeconds(2))
            .setTriggerContentMaxDelay(Duration.ofSeconds(10))
            .build()
        val request = OneTimeWorkRequestBuilder<NewShotWorker>().setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniqueWork(OBSERVER, policy, request)
    }

    /** OCR of the existing screenshots, in batches, while the battery is not low. */
    fun startIndex(context: Context, policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<IndexWorker>()
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(INDEX, policy, request)
    }
}
