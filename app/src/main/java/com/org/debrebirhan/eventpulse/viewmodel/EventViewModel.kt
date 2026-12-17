package com.org.debrebirhan.eventpulse.viewmodel

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.data.Booking
import com.org.debrebirhan.eventpulse.data.local.EventPulseDatabase
import com.org.debrebirhan.eventpulse.data.local.TicketDao
import com.org.debrebirhan.eventpulse.data.toDomain
import com.org.debrebirhan.eventpulse.data.toEntity
import com.org.debrebirhan.eventpulse.data.toSummaryEntity
import com.org.debrebirhan.eventpulse.ui.isDateNotInPast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EventViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private var ticketDao: TicketDao? = null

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

    fun initDatabase(context: Context) {
        if (ticketDao == null) {
            ticketDao = EventPulseDatabase.getDatabase(context.applicationContext).ticketDao()
        }
    }

    // ---------------- FETCH EVENTS ----------------
    fun fetchEvents(context: Context? = null) {
        context?.let { initDatabase(it) }
        isFetching.value = true

        // 1. Instantly load cached events from Room if available
        viewModelScope.launch(Dispatchers.IO) {
            val cachedSummaries = ticketDao?.getAllEventSummaries() ?: emptyList()
            if (cachedSummaries.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    if (_events.value.isEmpty()) {
                        _events.value = cachedSummaries.map { it.toDomain() }
                    }
                }
            }
        }

        // 2. Query Firestore for fresh events
        db.collection("events")
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    doc.toObject(Event::class.java)?.let { event ->
                        event.copy(id = doc.id, isOfflineCached = false)
                    }
                }.filter {
                    it.status.equals("published", ignoreCase = true) ||
                    it.status.equals("approved", ignoreCase = true)
                }.sortedByDescending { it.createdAt }

                _events.value = list
                isFetching.value = false

                // Save event summaries to Room cache asynchronously
                viewModelScope.launch(Dispatchers.IO) {
                    ticketDao?.insertEventSummaries(list.map { it.toSummaryEntity() })
                }
            }
            .addOnFailureListener {
                // Network failed/offline - ensure cached events are loaded
                if (_events.value.isEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        val cached = ticketDao?.getAllEventSummaries() ?: emptyList()
                        withContext(Dispatchers.Main) {
                            _events.value = cached.map { it.toDomain() }
                        }
                    }
                }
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
    fun fetchMyTickets(userId: String, context: Context? = null) {
        if (userId.isBlank()) return

        context?.let { initDatabase(it) }

        // 1. Instantly load local Room cached tickets
        viewModelScope.launch(Dispatchers.IO) {
            val cached = ticketDao?.getTicketsByUserId(userId) ?: emptyList()
            if (cached.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    if (_myTickets.value.isEmpty()) {
                        _myTickets.value = cached.map { it.toDomain() }
                    }
                }
            }
        }

        // 2. Query Firestore for fresh ticket data
        db.collection("bookings")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { result ->
                val remoteTickets = result.documents.mapNotNull { doc ->
                    doc.toObject(Booking::class.java)?.let { booking ->
                        booking.copy(bookingId = doc.id, isOfflineCached = false)
                    }
                }

                _myTickets.value = remoteTickets

                // Persist fresh tickets into Room cache
                viewModelScope.launch(Dispatchers.IO) {
                    ticketDao?.insertTickets(remoteTickets.map { it.toEntity(isOfflineCached = true) })
                }
            }
            .addOnFailureListener {
                // Network failed or offline - keep Room cached tickets in _myTickets
                if (_myTickets.value.isEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        val cached = ticketDao?.getTicketsByUserId(userId) ?: emptyList()
                        withContext(Dispatchers.Main) {
                            _myTickets.value = cached.map { it.toDomain() }
                        }
                    }
                }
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

        val updatedEventToSave = event.copy(updatedAt = System.currentTimeMillis())

        db.collection("events")
            .document(event.id)
            .set(updatedEventToSave)
            .addOnSuccessListener {
                fetchEvents()
                if (event.organizerId.isNotEmpty()) {
                    fetchOrganizerEvents(event.organizerId)
                }

                // Notify all active booked attendees about the event update
                db.collection("bookings")
                    .whereEqualTo("eventId", event.id)
                    .get()
                    .addOnSuccessListener { snapshot ->
                        val activeUserIds = snapshot.documents
                            .mapNotNull { doc -> doc.toObject(Booking::class.java) }
                            .filter { !it.status.equals("cancelled", ignoreCase = true) && it.userId.isNotBlank() }
                            .map { it.userId }
                            .distinct()

                        activeUserIds.forEach { attendeeUid ->
                            val notifRef = db.collection("users")
                                .document(attendeeUid)
                                .collection("notifications")
                                .document()

                            val notificationMap = mapOf(
                                "id" to notifRef.id,
                                "title" to "Event Updated 📢",
                                "message" to "The organizer has updated details for '${event.title}'. Tap to view the updated event details.",
                                "type" to "EVENT_UPDATE",
                                "eventId" to event.id,
                                "timestamp" to System.currentTimeMillis(),
                                "isRead" to false
                            )
                            notifRef.set(notificationMap)
                        }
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
            .get()
            .addOnSuccessListener { eventDoc ->
                val eventDate = eventDoc.getString("date") ?: ""
                val isUpcoming = isDateNotInPast(eventDate)

                db.collection("bookings")
                    .whereEqualTo("eventId", eventId)
                    .get()
                    .addOnSuccessListener { snapshot ->
                        val activeBookings = snapshot.documents.mapNotNull { doc ->
                            doc.toObject(Booking::class.java)
                        }.filter { !it.status.equals("cancelled", ignoreCase = true) }

                        // Block deletion ONLY IF the event is active/upcoming AND has active bookings
                        if (isUpcoming && activeBookings.isNotEmpty()) {
                            onError("There are ${activeBookings.size} active attendee booking(s) for this upcoming event. Active events cannot be deleted until completed.")
                            return@addOnSuccessListener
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
                    .addOnFailureListener { e ->
                        onError("Failed to verify event bookings: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                onError("Failed to load event: ${e.message}")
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
                viewModelScope.launch(Dispatchers.IO) {
                    ticketDao?.deleteTicketById(bookingId)
                }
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
            .addOnSuccessListener { docRef ->
                val createdBooking = booking.copy(bookingId = docRef.id)
                viewModelScope.launch(Dispatchers.IO) {
                    ticketDao?.insertTicket(createdBooking.toEntity(isOfflineCached = true))
                }
                fetchMyTickets(booking.userId)
                onSuccess()
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Failed to book ticket")
            }
    }

    // ---------------- BOOK TICKET TRANSACTIONALLY ----------------
    fun bookTicketTransactionally(
        booking: Booking,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val eventRef = db.collection("events").document(booking.eventId)
        val bookingRef = db.collection("bookings").document(booking.bookingId)

        db.runTransaction { transaction ->
            val eventSnapshot = transaction.get(eventRef)

            if (!eventSnapshot.exists()) {
                throw Exception("Event does not exist.")
            }

            val capacityString = eventSnapshot.getString("capacity") ?: "0"
            val capacity = capacityString.toIntOrNull() ?: 0
            val bookedCount = eventSnapshot.getLong("bookedCount")?.toInt() ?: 0

            if (bookedCount >= capacity) {
                throw Exception("Event is fully booked.")
            }

            // Increment the booked count on the event
            transaction.update(eventRef, "bookedCount", bookedCount + 1)

            // Save the booking document
            transaction.set(bookingRef, booking)

            null
        }.addOnSuccessListener {
            viewModelScope.launch(Dispatchers.IO) {
                ticketDao?.insertTicket(booking.toEntity(isOfflineCached = true))
            }
            fetchMyTickets(booking.userId)
            onSuccess()
        }.addOnFailureListener { e ->
            onError(e.message ?: "Failed to book ticket due to capacity.")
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

        // Helper: Case-insensitive check matching full ID, 8-char prefix, or ticket number
        fun isCodeMatch(booking: Booking, docId: String): Boolean {
            val c = cleanCode
            return docId.equals(c, ignoreCase = true) ||
                   booking.bookingId.equals(c, ignoreCase = true) ||
                   booking.ticketNumber.equals(c, ignoreCase = true) ||
                   booking.bookingId.take(8).equals(c, ignoreCase = true) ||
                   docId.take(8).equals(c, ignoreCase = true) ||
                   (c.length == 8 && booking.bookingId.take(8).equals(c, ignoreCase = true)) ||
                   (c.length == 8 && docId.take(8).equals(c, ignoreCase = true))
        }

        // Execute atomic Firestore transaction on the matched booking document
        fun runCheckInTransaction(docId: String, initialBooking: Booking) {
            val docRef = db.collection("bookings").document(docId)

            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    throw IllegalStateException("NOT_FOUND")
                }

                val currentBooking = snapshot.toObject(Booking::class.java)?.copy(bookingId = snapshot.id)
                    ?: initialBooking.copy(bookingId = snapshot.id)

                // 1. Event Association check inside atomic transaction (primary match by eventId)
                val isEventMatch = when {
                    !targetEventId.isNullOrBlank() && currentBooking.eventId.isNotBlank() -> currentBooking.eventId == targetEventId
                    !targetEventTitle.isNullOrBlank() && currentBooking.eventTitle.isNotBlank() -> currentBooking.eventTitle.equals(targetEventTitle, ignoreCase = true)
                    else -> true
                }

                if (!isEventMatch) {
                    throw IllegalStateException("EVENT_MISMATCH:${currentBooking.eventTitle}")
                }

                // 2. Cancellation check inside atomic transaction
                if (currentBooking.status.equals("cancelled", ignoreCase = true)) {
                    throw IllegalStateException("CANCELLED")
                }

                // 3. Expiration check inside atomic transaction
                val cleanDate = currentBooking.eventDate.trim()
                if (cleanDate.isNotBlank()) {
                    val dateFormats = listOf("yyyy-MM-dd", "MMM dd, yyyy", "MM/dd/yyyy", "dd/MM/yyyy", "yyyy/MM/dd", "dd MMM yyyy")
                    var isExpired = false
                    for (df in dateFormats) {
                        try {
                            val sdf = java.text.SimpleDateFormat(df, java.util.Locale.ENGLISH)
                            sdf.isLenient = true
                            val parsedDate = sdf.parse(cleanDate)
                            if (parsedDate != null) {
                                val calEvent = java.util.Calendar.getInstance().apply {
                                    time = parsedDate
                                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                                    set(java.util.Calendar.MINUTE, 59)
                                    set(java.util.Calendar.SECOND, 59)
                                    set(java.util.Calendar.MILLISECOND, 999)
                                }
                                val calToday = java.util.Calendar.getInstance()
                                if (calEvent.timeInMillis < calToday.timeInMillis) {
                                    isExpired = true
                                    break
                                }
                            }
                        } catch (_: Exception) {}
                    }
                    if (isExpired) {
                        throw IllegalStateException("EXPIRED:${currentBooking.eventDate}")
                    }
                }

                // 4. Atomic duplicate check-in check
                if (currentBooking.checkedIn) {
                    val checkedInAtTime = currentBooking.checkedInAt ?: 0L
                    throw IllegalStateException("ALREADY_USED:$checkedInAtTime")
                }

                // 5. Perform atomic update of check-in fields
                val checkInTime = System.currentTimeMillis()
                transaction.update(docRef, mapOf(
                    "checkedIn" to true,
                    "checkedInAt" to checkInTime
                ))

                currentBooking.copy(checkedIn = true, checkedInAt = checkInTime)
            }.addOnSuccessListener { updatedBooking ->
                onResult(
                    TicketValidationResult.Valid(
                        booking = updatedBooking,
                        message = "Valid Ticket! Check-in recorded for ${updatedBooking.eventTitle}."
                    )
                )
            }.addOnFailureListener { e ->
                val msg = e.message ?: ""
                when {
                    msg.startsWith("ALREADY_USED") -> {
                        val timeVal = msg.substringAfter("ALREADY_USED:").toLongOrNull()
                        onResult(TicketValidationResult.AlreadyUsed(booking = initialBooking, checkedInAt = timeVal))
                    }
                    msg.startsWith("EXPIRED") -> {
                        val dateVal = msg.substringAfter("EXPIRED:")
                        onResult(TicketValidationResult.Expired(booking = initialBooking, eventDate = dateVal))
                    }
                    msg.startsWith("EVENT_MISMATCH") -> {
                        val titleVal = msg.substringAfter("EVENT_MISMATCH:")
                        onResult(TicketValidationResult.Invalid("Ticket belongs to another event: '$titleVal'"))
                    }
                    msg == "CANCELLED" -> {
                        onResult(TicketValidationResult.Invalid("This booking has been cancelled."))
                    }
                    msg == "NOT_FOUND" -> {
                        onResult(TicketValidationResult.Invalid("No booking found with ID: $cleanCode"))
                    }
                    else -> {
                        onResult(TicketValidationResult.Invalid("Check-in failed: ${e.message}"))
                    }
                }
            }
        }

        // Case-insensitive & 8-char lookup strategy
        if (!targetEventId.isNullOrBlank()) {
            db.collection("bookings")
                .whereEqualTo("eventId", targetEventId)
                .get()
                .addOnSuccessListener { queryResult ->
                    val matchDoc = queryResult.documents.find { doc ->
                        val b = doc.toObject(Booking::class.java)?.copy(bookingId = doc.id)
                        b != null && isCodeMatch(b, doc.id)
                    }
                    if (matchDoc != null) {
                        val booking = matchDoc.toObject(Booking::class.java)?.copy(bookingId = matchDoc.id)!!
                        runCheckInTransaction(matchDoc.id, booking)
                    } else {
                        // Fallback: check all bookings in case booking's eventId is empty/mismatched or query by eventTitle
                        db.collection("bookings")
                            .get()
                            .addOnSuccessListener { allDocs ->
                                val fallbackDoc = allDocs.documents.find { doc ->
                                    val b = doc.toObject(Booking::class.java)?.copy(bookingId = doc.id)
                                    b != null && isCodeMatch(b, doc.id)
                                }
                                if (fallbackDoc != null) {
                                    val booking = fallbackDoc.toObject(Booking::class.java)?.copy(bookingId = fallbackDoc.id)!!
                                    runCheckInTransaction(fallbackDoc.id, booking)
                                } else {
                                    onResult(TicketValidationResult.Invalid("Invalid Ticket. No booking found matching code: $cleanCode"))
                                }
                            }
                            .addOnFailureListener {
                                onResult(TicketValidationResult.Invalid("No booking found matching code: $cleanCode"))
                            }
                    }
                }
                .addOnFailureListener {
                    onResult(TicketValidationResult.Invalid("Error looking up booking: ${it.message}"))
                }
        } else {
            // No target event specified: Search all bookings for case-insensitive / 8-char match
            db.collection("bookings")
                .document(cleanCode)
                .get()
                .addOnSuccessListener { directDoc ->
                    if (directDoc.exists()) {
                        val booking = directDoc.toObject(Booking::class.java)?.copy(bookingId = directDoc.id)
                        if (booking != null) {
                            runCheckInTransaction(directDoc.id, booking)
                            return@addOnSuccessListener
                        }
                    }

                    db.collection("bookings")
                        .get()
                        .addOnSuccessListener { allDocs ->
                            val matchDoc = allDocs.documents.find { doc ->
                                val b = doc.toObject(Booking::class.java)?.copy(bookingId = doc.id)
                                b != null && isCodeMatch(b, doc.id)
                            }
                            if (matchDoc != null) {
                                val booking = matchDoc.toObject(Booking::class.java)?.copy(bookingId = matchDoc.id)!!
                                runCheckInTransaction(matchDoc.id, booking)
                            } else {
                                onResult(TicketValidationResult.Invalid("Invalid Ticket. No booking found matching code: $cleanCode"))
                            }
                        }
                        .addOnFailureListener {
                            onResult(TicketValidationResult.Invalid("Invalid Ticket. No booking found matching code: $cleanCode"))
                        }
                }
                .addOnFailureListener { e ->
                    onResult(TicketValidationResult.Invalid("Database error: ${e.message}"))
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
        verifyAndCheckInTicket(inputCode, eventId, eventTitle) { result ->
            when (result) {
                is TicketValidationResult.Valid -> onResult(true, result.booking, result.message)
                is TicketValidationResult.AlreadyUsed -> onResult(false, result.booking, "ALREADY USED! Ticket was already checked in.")
                is TicketValidationResult.Expired -> onResult(false, result.booking, "EXPIRED! Event date (${result.eventDate}) has passed.")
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
    data class Expired(val booking: Booking, val eventDate: String) : TicketValidationResult
    data class Invalid(val reason: String) : TicketValidationResult
}
