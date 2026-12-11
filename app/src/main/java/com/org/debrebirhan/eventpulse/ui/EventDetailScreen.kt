package com.org.debrebirhan.eventpulse.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.org.debrebirhan.eventpulse.data.Booking
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.navigation.BottomNavItem
import com.org.debrebirhan.eventpulse.ui.components.EventMapPreview
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    event: Event,
    authViewModel: AuthViewModel,
    eventViewModel: EventViewModel = viewModel(),
    navController: NavController,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val userMap by authViewModel.userData.collectAsState()
    val userRole = userMap?.get("role")?.toString() ?: "Attendee"
    val currentUserId = authViewModel.currentUserId ?: ""

    val isOrganizer = userRole == "Organizer" || (currentUserId.isNotEmpty() && currentUserId == event.organizerId)

    var bookings by remember { mutableStateOf<List<Booking>>(emptyList()) }
    var isLoadingBookings by remember { mutableStateOf(false) }

    // State for Status & Deletion
    var currentStatus by remember(event.status) { mutableStateOf(event.status) }
    var isUpdatingStatus by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Ticket Verification / Scan state
    var inputCode by remember { mutableStateOf("") }
    var verificationResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LaunchedEffect(event.id, isOrganizer, currentUserId) {
        if (isOrganizer) {
            isLoadingBookings = true
            eventViewModel.fetchEventBookings(event.id, event.title) { list ->
                bookings = list
                isLoadingBookings = false
            }
        } else if (currentUserId.isNotEmpty()) {
            eventViewModel.fetchMyTickets(currentUserId)
        }
    }
    
    val myTickets by eventViewModel.myTickets
    val hasAlreadyBooked = myTickets.any { it.eventId == event.id }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Event?", fontWeight = FontWeight.Bold) },
            text = { 
                if (bookings.isNotEmpty()) {
                    Text("This event has active bookings. You cannot delete an event that has booked tickets. You can set it to Draft instead.")
                } else {
                    Text("Are you sure you want to delete this event? This action cannot be undone.")
                }
            },
            confirmButton = {
                if (bookings.isEmpty()) {
                    Button(
                        onClick = {
                            showDeleteDialog = false
                            eventViewModel.deleteEvent(
                                eventId = event.id,
                                organizerId = currentUserId,
                                onSuccess = {
                                    Toast.makeText(context, "Event deleted successfully!", Toast.LENGTH_SHORT).show()
                                    onBack()
                                },
                                onError = { err ->
                                    Toast.makeText(context, "Delete failed: $err", Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) {
                        Text("Delete", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(if (bookings.isEmpty()) "Cancel" else "OK")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isOrganizer) "Organizer - ${androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.event_details)}" else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.event_details), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {

            // --- EVENT IMAGE ---
            AsyncImage(
                model = event.imageUrl.ifEmpty {
                    "https://via.placeholder.com/400x250?text=Event+Image"
                },
                contentDescription = "Event Image",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                contentScale = ContentScale.Crop
            )

            Column(modifier = Modifier.padding(20.dp)) {

                // --- TITLE & STATUS BADGE ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        color = if (
                            currentStatus.equals("published", ignoreCase = true) ||
                            currentStatus.equals("approved", ignoreCase = true)
                        ) Color(0xFF2E7D32) else MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = currentStatus.uppercase(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // --- DATE & TIME ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "${event.date} • ${event.time}", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // --- LOCATION & MAP PREVIEW ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = event.location, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (event.latitude != null && event.longitude != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            EventMapPreview(
                                latitude = event.latitude,
                                longitude = event.longitude,
                                title = event.title
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    val lat = event.latitude
                                    val lng = event.longitude
                                    val label = Uri.encode(event.title)
                                    val mapUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")
                                    val intent = Intent(Intent.ACTION_VIEW, mapUri)
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "No maps app available to open navigation.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = "Navigate", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Get Directions / Navigation", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No map pin set for this venue.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(start = 30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // --- PRICE SECTION ---
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Ticket Price: ${event.price} ETB",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // --- ORGANIZER DASHBOARD CONTROLS & METRICS (ONLY FOR ORGANIZERS) ---
                if (isOrganizer) {

                    // ORGANIZER ACTIONS (EDIT, STATUS TOGGLE, DELETE)
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Organizer Actions", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { navController.navigate("edit_event/${event.id}") },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit", fontSize = 13.sp)
                                }

                                Button(
                                    onClick = {
                                        val nextStatus = if (currentStatus.equals("published", ignoreCase = true)) "draft" else "published"
                                        isUpdatingStatus = true
                                        val updatedEvent = event.copy(status = nextStatus)
                                        eventViewModel.updateEvent(
                                            event = updatedEvent,
                                            onSuccess = {
                                                currentStatus = nextStatus
                                                isUpdatingStatus = false
                                                Toast.makeText(context, "Status set to ${nextStatus.uppercase()}", Toast.LENGTH_SHORT).show()
                                            },
                                            onError = {
                                                isUpdatingStatus = false
                                                Toast.makeText(context, "Failed to change status", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    },
                                    modifier = Modifier.weight(1.3f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (currentStatus.equals("published", ignoreCase = true)) MaterialTheme.colorScheme.secondary else Color(0xFF27AE60)
                                    )
                                ) {
                                    if (isUpdatingStatus) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (currentStatus.equals("published", ignoreCase = true)) "Draft" else "Publish", fontSize = 12.sp)
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (bookings.isNotEmpty()) {
                                            Toast.makeText(context, "Cannot delete event: Attendees have already booked tickets. You can set it to Draft instead.", Toast.LENGTH_LONG).show()
                                        } else {
                                            showDeleteDialog = true
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    val totalCap = event.capacity.toIntOrNull() ?: 0
                    val bookedCount = bookings.size
                    val ticketsLeft = (totalCap - bookedCount).coerceAtLeast(0)
                    val priceVal = event.price.toDoubleOrNull() ?: 0.0
                    val totalRevenue = bookedCount * priceVal

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Organizer Event Analytics",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Card(
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Booked", fontSize = 11.sp, color = Color.Gray)
                                        Text("$bookedCount", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1976D2))
                                    }
                                }

                                Card(
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Tickets Left", fontSize = 11.sp, color = Color.Gray)
                                        Text("$ticketsLeft / $totalCap", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                Card(
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Booking Fee", fontSize = 11.sp, color = Color.Gray)
                                        Text("${totalRevenue.toInt()} ETB", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // --- TICKET & QR CODE VERIFICATION TOOL ---
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scan / Verify Booking QR Code", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Enter Booking ID or scanned QR code value to verify attendee entry and claim booking fee.", fontSize = 12.sp, color = Color.Gray)

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = inputCode,
                                onValueChange = {
                                    inputCode = it
                                    verificationResult = null
                                },
                                label = { Text("Booking ID / Ticket Number") },
                                placeholder = { Text("e.g. EP-4921 or 8-char Booking ID") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            eventViewModel.verifyBookingTicket(inputCode, event.id, event.title) { success, _, message ->
                                                verificationResult = Pair(success, message)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Verify", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    navController.navigate("qr_scanner?eventId=${event.id}")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Camera Scanner", fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    eventViewModel.verifyBookingTicket(inputCode, event.id, event.title) { success, _, message ->
                                        verificationResult = Pair(success, message)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify Manual Ticket ID", fontWeight = FontWeight.Bold)
                            }

                            verificationResult?.let { (success, message) ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = if (success) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (success) Icons.Default.CheckCircle else Icons.Default.Error,
                                            contentDescription = null,
                                            tint = if (success) Color(0xFF2E7D32) else Color.Red
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = message,
                                            fontSize = 13.sp,
                                            color = if (success) Color(0xFF2E7D32) else Color.Red,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // --- ATTENDEE BOOKINGS LIST ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Attendee Bookings (${bookings.size})",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )

                        TextButton(
                            onClick = {
                                isLoadingBookings = true
                                eventViewModel.fetchEventBookings(event.id, event.title) { list ->
                                    bookings = list
                                    isLoadingBookings = false
                                }
                            }
                        ) {
                            Text("Refresh List", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isLoadingBookings) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else if (bookings.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA))
                        ) {
                            Text(
                                text = "No attendees have booked tickets for this event yet.",
                                modifier = Modifier.padding(16.dp),
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        bookings.forEach { booking ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Booking ID: ${booking.bookingId.take(12)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        if (booking.ticketNumber.isNotEmpty()) {
                                            Text(
                                                text = "Ticket Pass: ${booking.ticketNumber}",
                                                fontSize = 12.sp,
                                                color = Color.DarkGray
                                            )
                                        }
                                        Text(
                                            text = "Status: ${booking.status.uppercase()}",
                                            fontSize = 11.sp,
                                            color = Color(0xFF2E7D32),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${booking.price} ETB",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                val clip = android.content.ClipData.newPlainText("Booking ID", booking.bookingId)
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "Booking ID copied to clipboard!", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy ID", tint = Color.Gray, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(30.dp))
                }

                // --- ABOUT SECTION ---
                Text(
                    text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.about_this_event),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = event.description.ifEmpty { "No description available for this event." },
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 24.sp
                )

                Spacer(modifier = Modifier.height(30.dp))

                // --- BOOK TICKET BUTTON (ONLY FOR ATTENDEES - ORGANIZERS CANNOT BOOK TICKETS) ---
                if (!isOrganizer) {
                    Button(
                        onClick = {
                            if (authViewModel.isUserLoggedIn()) {
                                if (!hasAlreadyBooked) {
                                    val encodedId = android.net.Uri.encode(event.id)
                                    val encodedTitle = android.net.Uri.encode(event.title)
                                    val encodedPrice = android.net.Uri.encode(event.price)
                                    val encodedDate = android.net.Uri.encode(event.date)
                                    val encodedTime = android.net.Uri.encode(event.time)
                                    navController.navigate("payment/$encodedId/$encodedTitle/$encodedPrice/$encodedDate?eventTime=$encodedTime")
                                } else {
                                    Toast.makeText(context, "You have already booked this event", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                navController.navigate("login")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        enabled = !hasAlreadyBooked,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = Color.Gray,
                            disabledContentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (hasAlreadyBooked) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.ticket_already_booked) else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.book_ticket_now),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(30.dp))
                }
            }
        }
    }
}
