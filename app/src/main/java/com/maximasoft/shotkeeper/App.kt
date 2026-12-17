package com.maximasoft.shotkeeper

import android.app.Application
import android.content.Context
import com.maximasoft.shotkeeper.ads.AdsManager
import com.maximasoft.shotkeeper.data.AppDatabase
import com.maximasoft.shotkeeper.data.ShotRepository
import com.maximasoft.shotkeeper.ocr.OcrEngine
import com.maximasoft.shotkeeper.ui.Perms
import com.maximasoft.shotkeeper.work.Notifier
import com.maximasoft.shotkeeper.work.Work
import kotlinx.coroutines.MainScope

/** Hand-made service locator: no DI framework needed for one module. */
class App : Application() {
    lateinit var prefs: Prefs private set
    lateinit var repo: ShotRepository private set
    val ads by lazy { AdsManager(this, MainScope()) }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        repo = ShotRepository(this, AppDatabase.build(this).shotDao(), OcrEngine(this), prefs)
        Notifier.createChannels(this)
        if (Perms.canRead(this)) Work.scheduleAll(this)
    }

    /** First time the user allows photo access. */
    fun onMediaAccessGranted() {
        // Older screenshots go to the cleanup queue silently; only new ones get a notification.
        if (prefs.lastSeenAddedSec == 0L) prefs.lastSeenAddedSec = System.currentTimeMillis() / 1000
        Work.scheduleAll(this)
    }

    companion object {
        fun of(context: Context) = context.applicationContext as App
    }
}
