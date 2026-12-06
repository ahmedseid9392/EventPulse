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

    // ---------------- VERIFY BOOKING / QR SCAN (FOR ORGANIZER) ----------------
    fun verifyBookingTicket(
        inputCode: String,
        eventId: String,
        eventTitle: String,
        onResult: (Boolean, Booking?, String) -> Unit
    ) {
        val cleanCode = inputCode.trim().removePrefix("Ticket:")
        if (cleanCode.isBlank()) {
            onResult(false, null, "Please enter a valid Booking ID or QR code value.")
            return
        }

        fetchEventBookings(eventId, eventTitle) { bookings ->
            val match = bookings.find {
                it.bookingId.equals(cleanCode, ignoreCase = true) ||
                it.ticketNumber.equals(cleanCode, ignoreCase = true) ||
                it.bookingId.take(8).equals(cleanCode, ignoreCase = true)
            }
            if (match != null) {
                onResult(true, match, "Valid Ticket! Booking ID: ${match.bookingId}")
            } else {
                onResult(false, null, "Invalid Ticket. No matching booking found for this event.")
            }
        }
    }
}