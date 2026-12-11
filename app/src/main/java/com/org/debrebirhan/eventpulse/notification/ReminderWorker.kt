package com.org.debrebirhan.eventpulse.notification

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val eventTitle = inputData.getString("eventTitle") ?: "Event Reminder"
        val eventDate = inputData.getString("eventDate") ?: ""
        val eventTime = inputData.getString("eventTime") ?: ""

        val timeInfo = if (eventTime.isNotBlank()) " at $eventTime" else ""
        val dateInfo = if (eventDate.isNotBlank()) " on $eventDate" else ""

        val notificationHelper = NotificationHelper(applicationContext)
        notificationHelper.createNotificationChannel()
        notificationHelper.showNotification(
            title = "Upcoming Event Reminder! ⏰",
            message = "Your event '$eventTitle' starts in 30 minutes! ($dateInfo$timeInfo)",
            channelId = NotificationHelper.DEFAULT_CHANNEL_ID
        )

        return Result.success()
    }
}
