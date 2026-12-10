package com.org.debrebirhan.eventpulse.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.firebase.firestore.FirebaseFirestore
import com.org.debrebirhan.eventpulse.data.PaymentRepository
import com.org.debrebirhan.eventpulse.notification.ReminderWorker
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import com.org.debrebirhan.eventpulse.data.Booking
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.res.stringResource
import com.org.debrebirhan.eventpulse.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    viewModel: AuthViewModel,
    eventViewModel: EventViewModel = viewModel(),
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
        try {
            val fullDateTimeString = "$eventDateString at $eventTimeString"
            val sdf = SimpleDateFormat("MMM dd, yyyy 'at' h:mm a", Locale.getDefault())
            val date = sdf.parse(fullDateTimeString)

            if (date != null) {
                val currentTime = System.currentTimeMillis()
                val eventTimeMillis = date.time

                if (eventTimeMillis > currentTime) {
                    val delay = (eventTimeMillis - 300000) - currentTime
                    val finalDelay = if (delay > 0) delay else 5000L

                    val reminderRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
                        .setInitialDelay(finalDelay, TimeUnit.MILLISECONDS)
                        .setInputData(workDataOf("eventTitle" to eventName))
                        .build()

                    WorkManager.getInstance(context).enqueue(reminderRequest)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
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

        val email = (userData?.get("email") as? String) ?: viewModel.currentUserEmail ?: "guest@eventpulse.app"
        val fullName = (userData?.get("fullName") as? String) ?: "Event User"
        val phone = (userData?.get("phoneNumber") as? String) ?: "0900000000"

        val nameParts = fullName.trim().split(" ")
        val firstName = nameParts.firstOrNull() ?: "Event"
        val lastName = if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else "User"

        val txRef = "EP-BOOKING-${UUID.randomUUID().toString().take(12)}"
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
                description = "Event ticket booking on EventPulse"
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
        AlertDialog(
            onDismissRequest = { },
            title = { Text(stringResource(R.string.chapa_sandbox_checkout), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(stringResource(R.string.complete_payment_instruction))
                    if (!errorMessage.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { currentTxRef?.let { verifyAndSaveBooking(it) } },
                    enabled = !isVerifying,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD35400))
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.verifying))
                    } else {
                        Text(stringResource(R.string.verify_payment), color = Color.White)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showCheckoutDialog = false
                        errorMessage = null
                    },
                    enabled = !isVerifying
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(48.dp)) },
            title = { Text(if (isFreeTicket) stringResource(R.string.free_ticket_issued) else stringResource(R.string.payment_verified_ticket_issued), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isFreeTicket) stringResource(R.string.free_ticket_success_message, eventName)
                    else stringResource(R.string.paid_ticket_success_message, eventName)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!isSaving) {
                            isSaving = true
                            val userId = viewModel.currentUserId

                            if (userId != null) {
                                // Double-check Firestore before saving to prevent duplicate bookings
                                db.collection("bookings")
                                    .whereEqualTo("userId", userId)
                                    .whereEqualTo("eventId", eventId)
                                    .get()
                                    .addOnSuccessListener { querySnapshot ->
                                        if (!querySnapshot.isEmpty) {
                                            isSaving = false
                                            Toast.makeText(context, context.getString(R.string.already_booked_ticket), Toast.LENGTH_LONG).show()
                                            onPaymentSuccess() // Redirect them away from payment screen
                                        } else {
                                            // Proceed with saving the new ticket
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD35400))
                ) {
                    Text(stringResource(R.string.view_my_tickets), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isFreeTicket) stringResource(R.string.claim_free_ticket) else stringResource(R.string.checkout), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isFreeTicket) stringResource(R.string.free_event_checkout) else stringResource(R.string.chapa_payment_gateway),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.DarkGray
            )

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(4.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(stringResource(R.string.event_name_label), fontSize = 14.sp, color = Color.Gray)
                    Text(eventName, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(stringResource(R.string.total_amount), fontSize = 14.sp, color = Color.Gray)
                    Text(
                        text = if (isFreeTicket) stringResource(R.string.free_etb) else stringResource(R.string.price_etb_format, price),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFD35400)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE0E0E0)),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFFD35400),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isFreeTicket) stringResource(R.string.free_ticket) else stringResource(R.string.payment_method_chapa),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.DarkGray
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isFreeTicket) stringResource(R.string.no_online_payment_needed) else stringResource(R.string.chapa_supported_methods),
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(errorMessage!!, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = { startCheckout() },
                enabled = !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD35400))
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isFreeTicket) stringResource(R.string.booking_free_ticket) else stringResource(R.string.initializing_chapa), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = if (isFreeTicket) stringResource(R.string.claim_free_ticket) else stringResource(R.string.pay_amount_with_chapa, price),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
