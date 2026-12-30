package com.sarthakhp.pockettools.videoshrink.run

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

private const val PROGRESS = "progress"
private const val NEWS = "news"
const val PROGRESS_ID = 1
const val READY_ID = 2
const val DONE_ID = 3
const val SUGGEST_ID = 4

class Notices(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java).apply {
        createNotificationChannel(NotificationChannel(PROGRESS, "Progress", NotificationManager.IMPORTANCE_LOW))
        createNotificationChannel(NotificationChannel(NEWS, "Videos", NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun progress(
        name: String,
        fraction: Float?,
        left: String?,
        cancel: PendingIntent,
        title: String = "Shrinking video",
    ): Notification =
        Notification.Builder(context, PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(listOfNotNull(left, name).joinToString(" · "))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, ((fraction ?: 0f) * 100).toInt(), fraction == null)
            .setContentIntent(open())
            .addAction(Notification.Action.Builder(null, "Cancel", cancel).build())
            .build()

    fun tell(id: Int, title: String, text: String) {
        val notice = Notification.Builder(context, NEWS)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open())
            .setAutoCancel(true)
            .build()
        manager.notify(id, notice)
    }

    fun update(notification: Notification) = manager.notify(PROGRESS_ID, notification)

    private fun open(): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
