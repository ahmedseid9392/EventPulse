package com.org.debrebirhan.eventpulse.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tickets")
data class TicketEntity(
    @PrimaryKey val bookingId: String,
    val eventId: String = "",
    val organizerId: String = "",
    val userId: String = "",
    val eventTitle: String = "",
    val eventDate: String = "",
    val eventLocation: String = "",
    val price: String = "0",
    val bookingDate: Long = System.currentTimeMillis(),
    val status: String = "confirmed",
    val paymentId: String = "",
    val ticketNumber: String = "",
    val checkedIn: Boolean = false,
    val checkedInAt: Long? = null,
    val lastSyncedAt: Long = System.currentTimeMillis(),
    val isOfflineCached: Boolean = true
)
