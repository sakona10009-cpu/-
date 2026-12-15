package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.audio.PlaybackService
import java.util.Calendar
import java.util.concurrent.TimeUnit

object EncouragementMessages {
    const val FIRST_SECTION_READ_CODE = "first_section_read"
    const val FIRST_SECTION_READ_TITLE = "بداية مباركة"
    const val FIRST_SECTION_READ_MSG = "فتح الله عليك، أتممت أول مقطع من الدعاء"

    const val FIRST_MEMORIZED_CODE = "first_section_memorized"
    const val FIRST_MEMORIZED_TITLE = "أولى خطوات الحفظ"
    const val FIRST_MEMORIZED_MSG = "أحسنت، بدأت أول خطوة في رحلة الحفظ"

    const val COMPLETED_SABAH_CODE = "completed_dua_sabah"
    const val COMPLETED_SABAH_TITLE = "إتمام دعاء الصباح"
    const val COMPLETED_SABAH_MSG = "أتممت دعاء الصباح، تقبّل الله منك"

    const val COMPLETED_KUMAYL_CODE = "completed_dua_kumayl"
    const val COMPLETED_KUMAYL_TITLE = "إتمام دعاء كميل"
    const val COMPLETED_KUMAYL_MSG = "إنجاز جميل، أكملت دعاء كميل"

    const val COMPLETED_REVIEW_CODE = "completed_review"
    const val COMPLETED_REVIEW_TITLE = "تثبيت الحفظ"
    const val COMPLETED_REVIEW_MSG = "استمرارك في المراجعة يساعدك على تثبيت الحفظ"

    const val WEEKLY_GOAL_CODE = "weekly_goal_completed"
    const val WEEKLY_GOAL_TITLE = "الهدف الأسبوعي"
    const val WEEKLY_GOAL_MSG = "أحسنت، أنجزت هدفك لهذا الأسبوع"
}

class EncouragementNotifier(private val context: Context) {
    private val appContext = context.applicationContext

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val playbackChannel = NotificationChannel(
                PlaybackService.CHANNEL_ID,
                appContext.getString(R.string.notification_channel_playback),
                NotificationManager.IMPORTANCE_LOW
            )
            val encouragementChannel = NotificationChannel(
                ENCOURAGEMENT_CHANNEL_ID,
                appContext.getString(R.string.notification_channel_encouragement),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(playbackChannel)
            manager.createNotificationChannel(encouragementChannel)
        }
    }

    fun showLocalNotification(id: Int, title: String, body: String) {
        ensureChannels()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, ENCOURAGEMENT_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(id, notification)
        }
    }

    fun scheduleDailyWirdReminder(enabled: Boolean, hour: Int, minute: Int) {
        val workManager = WorkManager.getInstance(appContext)
        if (!enabled) {
            workManager.cancelUniqueWork(DAILY_WIRD_WORK_NAME)
            return
        }

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val initialDelayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)

        val request = PeriodicWorkRequestBuilder<DailyWirdReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            DAILY_WIRD_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    companion object {
        const val ENCOURAGEMENT_CHANNEL_ID = "rifqat_encouragement_channel"
        const val DAILY_WIRD_WORK_NAME = "rifqat_daily_wird_reminder"
    }
}

class DailyWirdReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        EncouragementNotifier(applicationContext).showLocalNotification(
            id = 4001,
            title = "لحظة سكينة في رفقة الذكر",
            body = "متى ما تيسّر لك اليوم، بضع دقائق مع الذكر تملأ يومك طمأنينة وسكينة."
        )
        return Result.success()
    }
}
