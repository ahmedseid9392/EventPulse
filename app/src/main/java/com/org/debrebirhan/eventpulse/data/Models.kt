package com.org.debrebirhan.eventpulse.data

import com.org.debrebirhan.eventpulse.data.local.EventSummaryEntity
import com.org.debrebirhan.eventpulse.data.local.TicketEntity

// USER
data class User(
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val profileImageUrl: String = "",
    val role: String = "Attendee",
    val isApproved: Boolean = false,
    val approvalStatus: String = "pending",
    val approvalDocumentUrl: String = "",
    val approvalNotes: String = "",
    val isSubscribed: Boolean = false,
    val subscriptionPlan: String = "free",
    val orgName: String = "",
    val orgPhone: String = ""
)

// EVENT
data class Event(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val time: String = "",
    val location: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val organizerId: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val price: String = "0",
    val capacity: String = "0",
    val bookedCount: Int = 0,
    val status: String = "published",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val isOfflineCached: Boolean = false
)

// BOOKING / TICKET
data class Booking(
    val bookingId: String = "",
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
    val isOfflineCached: Boolean = false
)

// APP NOTIFICATION
data class AppNotification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "GENERAL",
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

// Mappings between Domain Models and Room Entities

fun Booking.toEntity(isOfflineCached: Boolean = true): TicketEntity = TicketEntity(
    bookingId = bookingId,
    eventId = eventId,
    organizerId = organizerId,
    userId = userId,
    eventTitle = eventTitle,
    eventDate = eventDate,
    eventLocation = eventLocation,
    price = price,
    bookingDate = bookingDate,
    status = status,
    paymentId = paymentId,
    ticketNumber = ticketNumber,
    checkedIn = checkedIn,
    checkedInAt = checkedInAt,
    lastSyncedAt = System.currentTimeMillis(),
    isOfflineCached = isOfflineCached
)

fun TicketEntity.toDomain(): Booking = Booking(
    bookingId = bookingId,
    eventId = eventId,
    organizerId = organizerId,
    userId = userId,
    eventTitle = eventTitle,
    eventDate = eventDate,
    eventLocation = eventLocation,
    price = price,
    bookingDate = bookingDate,
    status = status,
    paymentId = paymentId,
    ticketNumber = ticketNumber,
    checkedIn = checkedIn,
    checkedInAt = checkedInAt,
    isOfflineCached = isOfflineCached
)

fun Event.toSummaryEntity(): EventSummaryEntity = EventSummaryEntity(
    id = id,
    title = title,
    description = description,
    date = date,
    time = time,
    location = location,
    category = category,
    imageUrl = imageUrl,
    price = price,
    capacity = capacity,
    bookedCount = bookedCount,
    status = status,
    lastSyncedAt = System.currentTimeMillis()
)

fun EventSummaryEntity.toDomain(): Event = Event(
    id = id,
    title = title,
    description = description,
    date = date,
    time = time,
    location = location,
    category = category,
    imageUrl = imageUrl,
    price = price,
    capacity = capacity,
    bookedCount = bookedCount,
    status = status,
    isOfflineCached = true
)
