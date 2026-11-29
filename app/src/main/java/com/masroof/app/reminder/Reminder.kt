package com.masroof.app.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.masroof.app.MainActivity
import com.masroof.app.R
import com.masroof.app.data.AppDatabase
import com.masroof.app.data.AppSettings
import com.masroof.app.data.SettingsStore
import com.masroof.app.data.computeSummary
import com.masroof.app.data.formatMoney
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * تذكير نهاية اليوم (اختياري ولطيف: إشعار صامت بدون صوت).
 * الفكرة: شغلانة واحدة مجدولة على الوقت اللي اخترته، ولما تشتغل بتعرض الإشعار وتجدول اللي بعدها لبكرة.
 */
object ReminderScheduler {
    private const val WORK_NAME = "daily_reminder"
    private const val CHANNEL_ID = "daily_reminder"
    private const val NOTIFICATION_ID = 1001

    fun schedule(context: Context, enabled: Boolean, minutesOfDay: Int) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayUntilNext(minutesOfDay), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private fun delayUntilNext(minutesOfDay: Int): Long {
        val now = ZonedDateTime.now()
        var next = now.toLocalDate()
            .atTime(minutesOfDay / 60, minutesOfDay % 60)
            .atZone(now.zone)
        if (!next.isAfter(now.plusMinutes(1))) next = next.plusDays(1)
        return Duration.between(now, next).toMillis()
    }

    internal suspend fun postNotification(context: Context, settings: AppSettings) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "تذكير نهاية اليوم",
            NotificationManager.IMPORTANCE_LOW
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val txs = AppDatabase.get(context).transactionDao().getSince(settings.periodStart)
        val summary = computeSummary(settings, txs, System.currentTimeMillis())
        val currency = settings.currency
        val text = if (summary.todaySpentMinor == 0L) {
            "لسه ما سجلتش مصاريف النهاردة. لو صرفت حاجة سجّلها دلوقتي."
        } else {
            "صرفت النهاردة ${formatMoney(summary.todaySpentMinor)} $currency، " +
                "والمتبقي ${formatMoney(summary.remainingMinor)} $currency."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_wallet)
            .setContentTitle("راجع مصاريف اليوم")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext).flow.first()
        if (settings.setupDone && settings.reminderEnabled) {
            try {
                ReminderScheduler.postNotification(applicationContext, settings)
            } catch (e: Exception) {
                // لو الإشعار فشل مش مشكلة، المهم نجدول تذكير بكرة.
            }
            ReminderScheduler.schedule(applicationContext, true, settings.reminderMinutes)
        }
        return Result.success()
    }
}
