package com.org.debrebirhan.eventpulse.notification

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.org.debrebirhan.eventpulse.data.Event

class EventPulseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        val updates = mapOf(
            "fcmToken" to token,
            "fcmTokenUpdatedAt" to System.currentTimeMillis()
        )
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .set(updates, SetOptions.merge())
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val notificationHelper = NotificationHelper(applicationContext)
        notificationHelper.createNotificationChannel()

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "HahuEvents Notification"

        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: remoteMessage.data["message"]
            ?: "You have a new update regarding your event."

        val type = remoteMessage.data["type"] ?: "GENERAL"
        val channelId = if (type == "REMINDER") {
            NotificationHelper.DEFAULT_CHANNEL_ID
        } else {
            NotificationHelper.UPDATES_CHANNEL_ID
        }

        notificationHelper.showNotification(
            title = title,
            message = body,
            channelId = channelId
        )

        // Save notification to user's Firestore collection for NotificationScreen
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (!uid.isNullOrBlank()) {
            val db = FirebaseFirestore.getInstance()
            val docRef = db.collection("users").document(uid).collection("notifications").document()
            val notificationMap = mapOf(
                "id" to docRef.id,
                "title" to title,
                "message" to body,
                "type" to type,
                "timestamp" to System.currentTimeMillis(),
                "isRead" to false
            )
            docRef.set(notificationMap)
        }

        // Reschedule local WorkManager reminder if an event update is received
        val eventId = remoteMessage.data["eventId"] ?: ""
        if (type == "EVENT_UPDATE" && eventId.isNotBlank()) {
            val eventTitle = remoteMessage.data["eventTitle"] ?: title
            val eventDate = remoteMessage.data["eventDate"] ?: ""
            val eventTime = remoteMessage.data["eventTime"] ?: ""

            if (eventDate.isNotBlank()) {
                ReminderScheduler.scheduleEventReminder(
                    context = applicationContext,
                    eventId = eventId,
                    eventTitle = eventTitle,
                    eventDate = eventDate,
                    eventTime = eventTime
                )
            } else {
                // Fetch updated event from Firestore to reschedule accurately
                FirebaseFirestore.getInstance().collection("events").document(eventId)
                    .get()
                    .addOnSuccessListener { doc ->
                        if (doc.exists()) {
                            val event = doc.toObject(Event::class.java)
                            if (event != null) {
                                ReminderScheduler.scheduleEventReminder(
                                    context = applicationContext,
                                    eventId = event.id.ifBlank { doc.id },
                                    eventTitle = event.title,
                                    eventDate = event.date,
                                    eventTime = event.time
                                )
                            }
                        }
                    }
            }
        }
    }
}
