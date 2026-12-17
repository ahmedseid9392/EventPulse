package com.org.debrebirhan.eventpulse.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    /**
     * Parses flexible date and time strings into Epoch Milliseconds.
     * Supports formats like:
     * Dates: "yyyy-MM-dd", "MMM dd, yyyy", "MM/dd/yyyy", "dd/MM/yyyy", "yyyy/MM/dd", "dd MMM yyyy"
     * Times: "h:mm a", "hh:mm a", "H:mm", "HH:mm", "H:mm:ss"
     */
    fun parseEventDateTime(dateString: String, timeString: String): Long? {
        val cleanDate = dateString.trim()
        val cleanTime = timeString.trim()
        if (cleanDate.isBlank()) return null

        val dateFormats = listOf(
            "yyyy-MM-dd",
            "MMM dd, yyyy",
            "MM/dd/yyyy",
            "dd/MM/yyyy",
            "yyyy/MM/dd",
            "dd MMM yyyy",
            "EEEE, MMM dd, yyyy"
        )

        val timeFormats = listOf(
            "h:mm a",
            "hh:mm a",
            "H:mm",
            "HH:mm",
            "H:mm:ss"
        )

        // 1. Try matching combined date + time
        if (cleanTime.isNotBlank()) {
            for (df in dateFormats) {
                for (tf in timeFormats) {
                    try {
                        val pattern = "$df $tf"
                        val sdf = SimpleDateFormat(pattern, Locale.ENGLISH)
                        sdf.isLenient = true
                        val date = sdf.parse("$cleanDate $cleanTime")
                        if (date != null) return date.time
                    } catch (_: Exception) {}
                }
            }
        }

        // 2. Fallback: Parse date only and default time to 9:00 AM
        for (df in dateFormats) {
            try {
                val sdf = SimpleDateFormat(df, Locale.ENGLISH)
                sdf.isLenient = true
                val date = sdf.parse(cleanDate)
                if (date != null) {
                    val cal = Calendar.getInstance().apply {
                        time = date
                        set(Calendar.HOUR_OF_DAY, 9)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    return cal.timeInMillis
                }
            } catch (_: Exception) {}
        }

        return null
    }

    /**
     * Schedules or reschedules a WorkManager reminder for 30 minutes before the event.
     * Prevents scheduling for past events.
     */
    fun scheduleEventReminder(
        context: Context,
        eventId: String,
        eventTitle: String,
        eventDate: String,
        eventTime: String
    ) {
        val eventTimeMillis = parseEventDateTime(eventDate, eventTime) ?: return
        val currentTimeMillis = System.currentTimeMillis()

        // Prevent reminders for past events
        if (eventTimeMillis <= currentTimeMillis) {
            return
        }

        // Target reminder time is 60 minutes before event start (60 * 60 * 1000 ms = 3,600,000 ms)
        val reminderLeadTimeMs = 60 * 60 * 1000L
        val targetReminderTimeMs = eventTimeMillis - reminderLeadTimeMs

        val initialDelay = if (targetReminderTimeMs > currentTimeMillis) {
            targetReminderTimeMs - currentTimeMillis
        } else {
            // If event starts in less than 60 minutes, trigger immediate 5-second reminder
            5000L
        }

        val workTag = if (eventId.isNotBlank()) "reminder_$eventId" else "reminder_${eventTitle.hashCode()}"

        val reminderRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    "eventId" to eventId,
                    "eventTitle" to eventTitle,
                    "eventDate" to eventDate,
                    "eventTime" to eventTime
                )
            )
            .addTag(workTag)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            workTag,
            ExistingWorkPolicy.REPLACE,
            reminderRequest
        )
    }

    /**
     * Cancels any existing reminder for an event.
     */
    fun cancelEventReminder(context: Context, eventId: String) {
        if (eventId.isNotBlank()) {
            WorkManager.getInstance(context).cancelUniqueWork("reminder_$eventId")
        }
    }
}
