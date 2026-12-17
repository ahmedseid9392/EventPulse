package com.org.debrebirhan.eventpulse.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.data.Booking
import com.org.debrebirhan.eventpulse.data.PaymentRepository
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    viewModel: AuthViewModel,
    eventViewModel: EventViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    eventId: String = "",
    eventName: String,
    eventDate: String,
    eventTime: String,
    price: String,
    onBack: () -> Unit,
    onPaymentSuccess: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val paymentRepository = remember { PaymentRepository() }
    val userData by viewModel.userData.collectAsState()

    var currentTxRef by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val numericPrice = remember(price) {
        price.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
    }
    val isFreeTicket = numericPrice == 0.0 || price.equals("Free", ignoreCase = true) || price.trim() == "0"

    val db = FirebaseFirestore.getInstance()

    fun scheduleReminder(eventName: String, eventDateString: String, eventTimeString: String) {
        com.org.debrebirhan.eventpulse.notification.ReminderScheduler.scheduleEventReminder(
            context = context,
            eventId = eventId,
            eventTitle = eventName,
            eventDate = eventDateString,
            eventTime = eventTimeString
        )
    }

    val combinedDateTime = "$eventDate at $eventTime"

    fun launchChapaCheckoutUrl(url: String) {
        try {
            val customTabsIntent = CustomTabsIntent.Builder().build()
            customTabsIntent.launchUrl(context, Uri.parse(url))
        } catch (e: Exception) {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(browserIntent)
        }
    }

    fun saveBookingToFirestore(txRef: String) {
        val userId = viewModel.currentUserId
        if (userId == null) {
            isProcessing = false
            isVerifying = false
            errorMessage = "User session invalid."
            return
        }

        db.collection("bookings")
            .whereEqualTo("userId", userId)
            .whereEqualTo("eventId", eventId)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    isProcessing = false
                    isVerifying = false
                    showCheckoutDialog = false
                    Toast.makeText(context, context.getString(R.string.already_booked_ticket), Toast.LENGTH_LONG).show()
                    onPaymentSuccess()
                } else {
                    val bookingId = UUID.randomUUID().toString()
                    val ticketNumber = "EP-${(1000..9999).random()}"

                    val bookingData = hashMapOf(
                        "bookingId" to bookingId,
                        "eventId" to eventId,
                        "userId" to userId,
                        "eventTitle" to eventName,
                        "eventDate" to combinedDateTime,
                        "price" to if (isFreeTicket) "0" else price,
                        "status" to "confirmed",
                        "paymentId" to txRef,
                        "ticketNumber" to ticketNumber,
                        "bookingDate" to System.currentTimeMillis()
                    )

                    db.collection("bookings")
                        .document(bookingId)
                        .set(bookingData)
                        .addOnSuccessListener {
                            scheduleReminder(eventName, eventDate, eventTime)
                            viewModel.fetchUserTickets()

                            // 1. Send confirmation notification to Attendee
                            val attendeeNotifRef = db.collection("users").document(userId).collection("notifications").document()
                            val attendeeNotif = mapOf(
                                "id" to attendeeNotifRef.id,
                                "title" to "Ticket Pass Confirmed! 🎟️",
                                "message" to "Your ticket pass for '$eventName' ($combinedDateTime) has been issued and saved to My Tickets.",
                                "type" to "TICKET",
                                "timestamp" to System.currentTimeMillis(),
                                "isRead" to false
                            )
                            attendeeNotifRef.set(attendeeNotif)

                            // 2. Send ticket booking alert notification to Organizer
                            db.collection("events").document(eventId).get().addOnSuccessListener { eventDoc ->
                                val organizerId = eventDoc.getString("organizerId") ?: ""
                                if (organizerId.isNotBlank()) {
                                    val orgNotifRef = db.collection("users").document(organizerId).collection("notifications").document()
                                    val orgNotif = mapOf(
                                        "id" to orgNotifRef.id,
                                        "title" to "New Ticket Booking! 🎟️",
                                        "message" to "An attendee booked a ticket pass for your event '$eventName'.",
                                        "type" to "TICKET",
                                        "timestamp" to System.currentTimeMillis(),
                                        "isRead" to false
                                    )
                                    orgNotifRef.set(orgNotif)
                                }
                            }

                            isProcessing = false
                            isVerifying = false
                            showCheckoutDialog = false
                            showSuccessDialog = true
                        }
                        .addOnFailureListener { e ->
                            isProcessing = false
                            isVerifying = false
                            errorMessage = "Failed to save booking: ${e.message}"
                        }
                }
            }
            .addOnFailureListener { e ->
                isProcessing = false
                isVerifying = false
                errorMessage = "Error checking existing ticket: ${e.message}"
            }
    }

    fun verifyAndSaveBooking(txRef: String) {
        if (txRef.startsWith("EP-FREE-")) {
            saveBookingToFirestore(txRef)
            return
        }

        isVerifying = true
        errorMessage = null

        coroutineScope.launch {
            val verifyResult = paymentRepository.verifyPayment(txRef)
            verifyResult.fold(
                onSuccess = {
                    saveBookingToFirestore(txRef)
                },
                onFailure = { error ->
                    isVerifying = false
                    errorMessage = error.message ?: "Payment status could not be verified."
                }
            )
        }
    }

    fun startCheckout() {
        isProcessing = true
        errorMessage = null

        if (isFreeTicket) {
            val freeTxRef = "EP-FREE-${UUID.randomUUID().toString().take(12)}"
            saveBookingToFirestore(freeTxRef)
            return
        }

        val email = (userData?.get("email") as? String) ?: viewModel.currentUserEmail ?: "guest@hahuevents.app"
        val fullName = (userData?.get("fullName") as? String) ?: "Event User"
        val phone = (userData?.get("phoneNumber") as? String) ?: "0900000000"

        val nameParts = fullName.trim().split(" ")
        val firstName = nameParts.firstOrNull() ?: "HahuEvents"
        val lastName = if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else "User"

        val txRef = "HE-BOOKING-${UUID.randomUUID().toString().take(12)}"
        currentTxRef = txRef

        coroutineScope.launch {
            val result = paymentRepository.initializePayment(
                amount = price,
                email = email,
                firstName = firstName,
                lastName = lastName,
                phoneNumber = phone,
                txRef = txRef,
                title = "Ticket: $eventName",
                description = "Event ticket booking on HahuEvents"
            )

            isProcessing = false
            result.fold(
                onSuccess = { checkoutUrl ->
                    if (checkoutUrl == "FREE_TICKET") {
                        saveBookingToFirestore(txRef)
                    } else {
                        showCheckoutDialog = true
                        launchChapaCheckoutUrl(checkoutUrl)
                    }
                },
                onFailure = { error ->
                    errorMessage = error.message ?: "Failed to start Chapa checkout."
                }
            )
        }
    }

    if (showCheckoutDialog && currentTxRef != null) {
        ConfirmDialog(
            title = stringResource(R.string.chapa_sandbox_checkout),
            message = stringResource(R.string.complete_payment_instruction) + if (!errorMessage.isNullOrEmpty()) "\n\n${errorMessage}" else "",
            confirmText = stringResource(R.string.verify_payment),
            cancelText = stringResource(R.string.cancel),
            onConfirm = { currentTxRef?.let { verifyAndSaveBooking(it) } },
            onDismiss = {
                showCheckoutDialog = false
                errorMessage = null
            }
        )
    }

    if (showSuccessDialog) {
        ConfirmDialog(
            title = if (isFreeTicket) stringResource(R.string.free_ticket_issued) else stringResource(R.string.payment_verified_ticket_issued),
            message = if (isFreeTicket) stringResource(R.string.free_ticket_success_message, eventName) else stringResource(R.string.paid_ticket_success_message, eventName),
            confirmText = stringResource(R.string.view_my_tickets),
            cancelText = null,
            onConfirm = {
                if (!isSaving) {
                    isSaving = true
                    val userId = viewModel.currentUserId

                    if (userId != null) {
                        db.collection("bookings")
                            .whereEqualTo("userId", userId)
                            .whereEqualTo("eventId", eventId)
                            .get()
                            .addOnSuccessListener { querySnapshot ->
                                if (!querySnapshot.isEmpty) {
                                    isSaving = false
                                    Toast.makeText(context, context.getString(R.string.already_booked_ticket), Toast.LENGTH_LONG).show()
                                    onPaymentSuccess()
                                } else {
                                    val bookingId = UUID.randomUUID().toString()
                                    val ticketNumber = "EP-${(1000..9999).random()}"

                                    val newBooking = Booking(
                                        bookingId = bookingId,
                                        eventId = eventId,
                                        userId = userId,
                                        eventTitle = eventName,
                                        eventDate = combinedDateTime,
                                        price = price,
                                        status = "confirmed",
                                        ticketNumber = ticketNumber,
                                        bookingDate = System.currentTimeMillis()
                                    )

                                    eventViewModel.bookTicketTransactionally(
                                        booking = newBooking,
                                        onSuccess = {
                                            scheduleReminder(eventName, eventDate, eventTime)
                                            viewModel.fetchUserTickets()
                                            showSuccessDialog = false
                                            isSaving = false
                                            onPaymentSuccess()
                                        },
                                        onError = { errorMessage ->
                                            isSaving = false
                                            showSuccessDialog = false
                                            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            }
                            .addOnFailureListener { e ->
                                isSaving = false
                                Toast.makeText(context, "Error checking existing tickets: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    } else {
                        isSaving = false
                        Toast.makeText(context, "User not found!", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (isFreeTicket) stringResource(R.string.claim_free_ticket) else stringResource(R.string.checkout),
                onBackClick = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isFreeTicket) stringResource(R.string.free_event_checkout) else stringResource(R.string.chapa_payment_gateway),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Order Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.event_name_label),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = eventName,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.total_amount),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = if (isFreeTicket) stringResource(R.string.free_etb) else stringResource(R.string.price_etb_format, price),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Payment Gateway info card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isFreeTicket) stringResource(R.string.free_ticket) else stringResource(R.string.payment_method_chapa),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isFreeTicket) stringResource(R.string.no_online_payment_needed) else stringResource(R.string.chapa_supported_methods),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.error
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            PrimaryButton(
                text = if (isFreeTicket) stringResource(R.string.claim_free_ticket) else stringResource(R.string.pay_amount_with_chapa, price),
                onClick = { startCheckout() },
                isLoading = isProcessing,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
