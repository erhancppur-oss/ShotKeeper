package com.maximasoft.shotkeeper.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.maximasoft.shotkeeper.R
import com.maximasoft.shotkeeper.data.ShotEntity
import com.maximasoft.shotkeeper.ui.MainActivity
import com.maximasoft.shotkeeper.ui.categoryLabel

object Notifier {
    private const val CH_NEW = "new_shots"
    private const val CH_EXPIRED = "expired_shots"
    const val ID_NEW = 1001
    const val ID_EXPIRED = 1002

    const val EXTRA_OPEN = "open"
    const val OPEN_BIN = "bin"

    fun createChannels(context: Context) {
        NotificationManagerCompat.from(context).createNotificationChannelsCompat(
            listOf(
                NotificationChannelCompat.Builder(CH_NEW, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName(context.getString(R.string.channel_new))
                    .setSound(null, null)
                    .setVibrationEnabled(false)
                    .build(),
                NotificationChannelCompat.Builder(CH_EXPIRED, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName(context.getString(R.string.channel_expired))
                    .build(),
            ),
        )
    }

    private fun canPost(context: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Max. 3 buttons fit in a notification: 1 / 7 / 30 days. Not answering = kept forever. */
    @SuppressLint("MissingPermission")
    fun showNewShots(context: Context, shots: List<ShotEntity>) {
        if (shots.isEmpty() || !canPost(context)) return
        val ids = shots.map { it.mediaId }.toLongArray()
        val newest = shots.maxBy { it.dateTaken }
        val thumb: Bitmap? = runCatching {
            context.contentResolver.loadThumbnail(Uri.parse(newest.uri), Size(720, 720), null)
        }.getOrNull()
        val title = if (shots.size == 1) {
            context.getString(R.string.notif_new_title, context.getString(categoryLabel(newest.category)))
        } else {
            context.getString(R.string.notif_new_title_many, shots.size)
        }
        val builder = NotificationCompat.Builder(context, CH_NEW)
            .setSmallIcon(R.drawable.ic_stat_shot)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.notif_new_body))
            .setContentIntent(openApp(context, null))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .addAction(0, context.getString(R.string.timer_1d), timer(context, ids, 1))
            .addAction(0, context.getString(R.string.timer_7d), timer(context, ids, 7))
            .addAction(0, context.getString(R.string.timer_30d), timer(context, ids, 30))
        if (thumb != null) {
            builder.setLargeIcon(thumb)
                .setStyle(NotificationCompat.BigPictureStyle().bigPicture(thumb).bigLargeIcon(null as Bitmap?))
        }
        NotificationManagerCompat.from(context).notify(ID_NEW, builder.build())
    }

    @SuppressLint("MissingPermission")
    fun showExpired(context: Context, count: Int) {
        if (count <= 0 || !canPost(context)) return
        val n = NotificationCompat.Builder(context, CH_EXPIRED)
            .setSmallIcon(R.drawable.ic_stat_shot)
            .setContentTitle(context.getString(R.string.notif_expired_title))
            .setContentText(context.getString(R.string.notif_expired_body, count))
            .setContentIntent(openApp(context, OPEN_BIN))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_EXPIRED, n)
    }

    private fun timer(context: Context, ids: LongArray, days: Int): PendingIntent {
        val intent = Intent(context, TimerActionReceiver::class.java)
            .putExtra(TimerActionReceiver.EXTRA_IDS, ids)
            .putExtra(TimerActionReceiver.EXTRA_DAYS, days)
        return PendingIntent.getBroadcast(
            context, days, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openApp(context: Context, open: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_OPEN, open)
        return PendingIntent.getActivity(
            context, if (open == null) 100 else 101, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
