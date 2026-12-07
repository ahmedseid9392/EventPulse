package com.org.debrebirhan.eventpulse.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.data.Booking

class EventViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    // ---------------- EVENTS ----------------
    private val _events = mutableStateOf<List<Event>>(emptyList())
    val events: State<List<Event>> = _events

    // ---------------- ORGANIZER EVENTS ----------------
    private val _organizerEvents = mutableStateOf<List<Event>>(emptyList())
    val organizerEvents: State<List<Event>> = _organizerEvents

    // ---------------- MY TICKETS ----------------
    private val _myTickets = mutableStateOf<List<Booking>>(emptyList())
    val myTickets: State<List<Booking>> = _myTickets

    // ---------------- LOADING ----------------
    var isFetching = mutableStateOf(false)
        private set

    // ---------------- FETCH EVENTS ----------------
    fun fetchEvents() {
        isFetching.value = true

        db.collection("events")
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    doc.toObject(Event::class.java)?.let { event ->
                        event.copy(id = doc.id)
                    }
                }.filter {
                    it.status.equals("published", ignoreCase = true) ||
                    it.status.equals("approved", ignoreCase = true)
                }.sortedByDescending { it.createdAt }

                _events.value = list
                isFetching.value = false
            }
            .addOnFailureListener {
                _events.value = emptyList()
                isFetching.value = false
            }
    }

    // ---------------- FETCH ORGANIZER EVENTS ----------------
    fun fetchOrganizerEvents(organizerId: String) {
        if (organizerId.isBlank()) return
        isFetching.value = true

        db.collection("events")
            .whereEqualTo("organizerId", organizerId)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    doc.toObject(Event::class.java)?.let { event ->
                        event.copy(id = doc.id)
                    }
                }.sortedByDescending { it.createdAt }

                _organizerEvents.value = list
                isFetching.value = false
            }
            .addOnFailureListener {
                _organizerEvents.value = emptyList()
                isFetching.value = false
            }
    }

    // ---------------- FETCH BY CATEGORY ----------------
    fun fetchEventsByCategory(category: String) {
        isFetching.value = true

        db.collection("events")
            .whereEqualTo("category", category)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    doc.toObject(Event::class.java)?.let { event ->
                        event.copy(id = doc.id)
                    }
                }.filter {
                    it.status.equals("published", ignoreCase = true) ||
                    it.status.equals("approved", ignoreCase = true)
                }.sortedByDescending { it.createdAt }

                _events.value = list
                isFetching.value = false
            }
            .addOnFailureListener {
                _events.value = emptyList()
                isFetching.value = false
            }
    }


    // ---------------- FETCH MY TICKETS ----------------
    fun fetchMyTickets(userId: String) {
        if (userId.isBlank()) return

        db.collection("bookings")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { result ->

                _myTickets.value = result.documents.mapNotNull { doc ->
                    doc.toObject(Booking::class.java)?.let { booking ->
                        booking.copy(bookingId = doc.id)
                    }
                }
            }
            .addOnFailureListener {
                _myTickets.value = emptyList()
            }
    }

    // ---------------- ADD EVENT ----------------
    fun addEvent(
        event: Event,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val eventToSave = if (event.createdAt == 0L) {
            event.copy(createdAt = System.currentTimeMillis())
        } else {
            event
        }

        db.collection("events")
            .add(eventToSave)
            .addOnSuccessListener { document ->
                fetchEvents()
                if (event.organizerId.isNotEmpty()) {
                    fetchOrganizerEvents(event.organizerId)
                }
                onSuccess()
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to add event")
            }
    }

    // ---------------- UPDATE EVENT ----------------
    fun updateEvent(
        event: Event,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (event.id.isBlank()) {
            onError("Event ID is missing")
            return
        }

        db.collection("events")
            .document(event.id)
            .set(event)
            .addOnSuccessListener {
                fetchEvents()
                if (event.organizerId.isNotEmpty()) {
                    fetchOrganizerEvents(event.organizerId)
                }
                onSuccess()
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to update event")
            }
    }

    // ---------------- DELETE EVENT ----------------
    fun deleteEvent(
        eventId: String,
        organizerId: String = "",
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (eventId.isBlank()) {
            onError("Event ID is missing")
            return
        }

        db.collection("events")
            .document(eventId)
            .delete()
            .addOnSuccessListener {
                fetchEvents()
                if (organizerId.isNotEmpty()) {
                    fetchOrganizerEvents(organizerId)
                }
                onSuccess()
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to delete event")
            }
    }

    // ---------------- DELETE TICKET ----------------
    fun deleteTicket(
        bookingId: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (bookingId.isBlank()) {
            onError("Booking ID is missing")
            return
        }

        db.collection("bookings")
            .document(bookingId)
            .delete()
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to delete ticket")
            }
    }

    // ---------------- CREATE BOOKING ----------------
    fun createBooking(
        booking: Booking,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        db.collection("bookings")
            .add(booking)
            .addOnSuccessListener {
                fetchMyTickets(booking.userId)
                onSuccess()
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to book ticket")
            }
    }

    // ---------------- FETCH EVENT BOOKINGS (FOR ORGANIZER) ----------------
    fun fetchEventBookings(eventId: String, eventTitle: String = "", onResult: (List<Booking>) -> Unit) {
        if (eventId.isBlank() && eventTitle.isBlank()) {
            onResult(emptyList())
            return
        }

        val query = if (eventId.isNotBlank()) {
            db.collection("bookings").whereEqualTo("eventId", eventId)
        } else {
            db.collection("bookings").whereEqualTo("eventTitle", eventTitle)
        }

        query.get()
            .addOnSuccessListener { result ->
                val bookings = result.documents.mapNotNull { doc ->
                    doc.toObject(Booking::class.java)?.copy(bookingId = doc.id)
                }
                onResult(bookings)
            }
            .addOnFailureListener {
                // Fallback to title if eventId query returned empty/failed
                if (eventId.isNotBlank() && eventTitle.isNotBlank()) {
                    db.collection("bookings").whereEqualTo("eventTitle", eventTitle)
                        .get()
                        .addOnSuccessListener { fallbackResult ->
                            val bookings = fallbackResult.documents.mapNotNull { doc ->
                                doc.toObject(Booking::class.java)?.copy(bookingId = doc.id)
                            }
                            onResult(bookings)
                        }
                        .addOnFailureListener { onResult(emptyList()) }
                } else {
                    onResult(emptyList())
                }
            }
    }

    // ---------------- VERIFY & CHECK-IN TICKET (ORGANIZER QR SCANNER) ----------------
    fun verifyAndCheckInTicket(
        inputCode: String,
        targetEventId: String? = null,
        targetEventTitle: String? = null,
        onResult: (TicketValidationResult) -> Unit
    ) {
        val cleanCode = inputCode.trim().removePrefix("Ticket:").trim()
        if (cleanCode.isBlank()) {
            onResult(TicketValidationResult.Invalid("Scanned QR code is empty or invalid."))
            return
        }

        onResult(TicketValidationResult.Validating)

        fun processBooking(docId: String, booking: Booking) {
            val finalBooking = booking.copy(bookingId = if (booking.bookingId.isNotBlank()) booking.bookingId else docId)

            // Event association validation
            if (!targetEventId.isNullOrBlank() && finalBooking.eventId.isNotBlank() && finalBooking.eventId != targetEventId) {
                onResult(TicketValidationResult.Invalid("Ticket belongs to another event: '${finalBooking.eventTitle}'"))
                return
            }
            if (!targetEventTitle.isNullOrBlank() && finalBooking.eventTitle.isNotBlank() && !finalBooking.eventTitle.equals(targetEventTitle, ignoreCase = true)) {
                onResult(TicketValidationResult.Invalid("Ticket is for '${finalBooking.eventTitle}', not '$targetEventTitle'"))
                return
            }

            // Status check
            if (finalBooking.status.equals("cancelled", ignoreCase = true)) {
                onResult(TicketValidationResult.Invalid("This booking has been cancelled."))
                return
            }

            // Duplicate check-in verification
            if (finalBooking.checkedIn) {
                onResult(TicketValidationResult.AlreadyUsed(finalBooking, finalBooking.checkedInAt))
                return
            }

            // Record check-in in Firestore
            val checkInTime = System.currentTimeMillis()
            val updates = mapOf(
                "checkedIn" to true,
                "checkedInAt" to checkInTime
            )

            db.collection("bookings")
                .document(docId)
                .update(updates)
                .addOnSuccessListener {
                    val checkedInBooking = finalBooking.copy(checkedIn = true, checkedInAt = checkInTime)
                    onResult(
                        TicketValidationResult.Valid(
                            booking = checkedInBooking,
                            message = "Valid Ticket! Check-in recorded for ${checkedInBooking.eventTitle}."
                        )
                    )
                }
                .addOnFailureListener { e ->
                    onResult(TicketValidationResult.Invalid("Failed to update check-in state: ${e.message}"))
                }
        }

        // Direct lookup by document ID
        db.collection("bookings")
            .document(cleanCode)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val booking = doc.toObject(Booking::class.java)?.copy(bookingId = doc.id)
                    if (booking != null) {
                        processBooking(doc.id, booking)
                        return@addOnSuccessListener
                    }
                }

                // Fallback query by bookingId
                db.collection("bookings")
                    .whereEqualTo("bookingId", cleanCode)
                    .get()
                    .addOnSuccessListener { queryResult ->
                        if (!queryResult.isEmpty) {
                            val matchDoc = queryResult.documents.first()
                            val booking = matchDoc.toObject(Booking::class.java)?.copy(bookingId = matchDoc.id)
                            if (booking != null) {
                                processBooking(matchDoc.id, booking)
                                return@addOnSuccessListener
                            }
                        }

                        // Fallback query by ticketNumber
                        db.collection("bookings")
                            .whereEqualTo("ticketNumber", cleanCode)
                            .get()
                            .addOnSuccessListener { ticketQueryResult ->
                                if (!ticketQueryResult.isEmpty) {
                                    val matchDoc = ticketQueryResult.documents.first()
                                    val booking = matchDoc.toObject(Booking::class.java)?.copy(bookingId = matchDoc.id)
                                    if (booking != null) {
                                        processBooking(matchDoc.id, booking)
                                        return@addOnSuccessListener
                                    }
                                }
                                onResult(TicketValidationResult.Invalid("Invalid Ticket. No booking found matching code: $cleanCode"))
                            }
                            .addOnFailureListener {
                                onResult(TicketValidationResult.Invalid("Invalid Ticket. No booking found matching code: $cleanCode"))
                            }
                    }
                    .addOnFailureListener {
                        onResult(TicketValidationResult.Invalid("Error looking up booking: ${it.message}"))
                    }
            }
            .addOnFailureListener { e ->
                onResult(TicketValidationResult.Invalid("Database error: ${e.message}"))
            }
    }

    // ---------------- VERIFY BOOKING / QR SCAN (FOR ORGANIZER) ----------------
    fun verifyBookingTicket(
        inputCode: String,
        eventId: String,
        eventTitle: String,
        onResult: (Boolean, Booking?, String) -> Unit
    ) {
        verifyAndCheckInTicket(inputCode, eventId, eventTitle) { result ->
            when (result) {
                is TicketValidationResult.Valid -> onResult(true, result.booking, result.message)
                is TicketValidationResult.AlreadyUsed -> onResult(false, result.booking, "ALREADY USED! Ticket was already checked in.")
                is TicketValidationResult.Invalid -> onResult(false, null, result.reason)
                TicketValidationResult.Validating, TicketValidationResult.Idle -> {}
            }
        }
    }
}

sealed interface TicketValidationResult {
    object Idle : TicketValidationResult
    object Validating : TicketValidationResult
    data class Valid(val booking: Booking, val message: String) : TicketValidationResult
    data class AlreadyUsed(val booking: Booking, val checkedInAt: Long?) : TicketValidationResult
    data class Invalid(val reason: String) : TicketValidationResult
}