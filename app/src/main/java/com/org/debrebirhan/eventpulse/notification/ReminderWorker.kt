package com.org.debrebirhan.eventpulse.notification

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val eventTitle = inputData.getString("eventTitle") ?: "Event Reminder"
        val eventDate = inputData.getString("eventDate") ?: ""
        val eventTime = inputData.getString("eventTime") ?: ""

        val timeInfo = if (eventTime.isNotBlank()) " at $eventTime" else ""
        val dateInfo = if (eventDate.isNotBlank()) " on $eventDate" else ""

        val notificationTitle = "Upcoming Event Reminder! ⏰"
        val notificationMessage = "Your event '$eventTitle' starts within 60 minutes! ($dateInfo$timeInfo)"

        val notificationHelper = NotificationHelper(applicationContext)
        notificationHelper.createNotificationChannel()
        notificationHelper.showNotification(
            title = notificationTitle,
            message = notificationMessage,
            channelId = NotificationHelper.DEFAULT_CHANNEL_ID
        )

        // Save reminder notification into Firestore for logged-in user
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (!uid.isNullOrBlank()) {
            val db = FirebaseFirestore.getInstance()
            val docRef = db.collection("users").document(uid).collection("notifications").document()
            val notificationMap = mapOf(
                "id" to docRef.id,
                "title" to notificationTitle,
                "message" to notificationMessage,
                "type" to "REMINDER",
                "timestamp" to System.currentTimeMillis(),
                "isRead" to false
            )
            docRef.set(notificationMap)
        }

        return Result.success()
    }
}
