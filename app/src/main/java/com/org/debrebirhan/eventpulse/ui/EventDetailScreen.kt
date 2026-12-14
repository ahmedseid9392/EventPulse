package com.org.debrebirhan.eventpulse.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.data.Booking
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.ui.components.*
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
        ConfirmDialog(
            title = stringResource(R.string.delete_event_title),
            message = if (bookings.isNotEmpty()) {
                "This event has active bookings. You cannot delete an event that has booked tickets. You can set it to Draft instead."
            } else {
                stringResource(R.string.delete_event_message, event.title)
            },
            confirmText = if (bookings.isEmpty()) stringResource(R.string.delete) else stringResource(R.string.ok),
            cancelText = if (bookings.isEmpty()) stringResource(R.string.cancel) else null,
            isDanger = bookings.isEmpty(),
            onConfirm = {
                showDeleteDialog = false
                if (bookings.isEmpty()) {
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
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (isOrganizer) "Organizer - ${stringResource(R.string.event_details)}" else stringResource(R.string.event_details),
                onBackClick = onBack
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = event.imageUrl.ifEmpty {
                        "https://via.placeholder.com/400x250?text=Event+Image"
                    },
                    contentDescription = event.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Column(modifier = Modifier.padding(16.dp)) {

                // --- TITLE & STATUS BADGE ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    StatusBadge(status = currentStatus)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // --- DATE & TIME ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${event.date} • ${event.time}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // --- LOCATION & MAP PREVIEW ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = event.location,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                if (event.latitude != null && event.longitude != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            EventMapPreview(
                                latitude = event.latitude,
                                longitude = event.longitude,
                                title = event.title
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            SecondaryButton(
                                text = "Get Directions / Navigation",
                                icon = Icons.Default.Navigation,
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
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // --- PRICE SECTION ---
                val priceNum = event.price.toDoubleOrNull() ?: 0.0
                val displayPrice = if (priceNum == 0.0 || event.price == "0") "Free" else "${event.price} ETB"

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ticket Price",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Text(
                            text = displayPrice,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // --- ABOUT SECTION ---
                Text(
                    text = stringResource(R.string.about_this_event),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = event.description.ifEmpty { "No description available for this event." },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 24.sp
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                // --- ORGANIZER DASHBOARD CONTROLS & METRICS ---
                if (isOrganizer) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Organizer Actions",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SecondaryButton(
                                    text = "Edit",
                                    icon = Icons.Default.Edit,
                                    onClick = { navController.navigate("edit_event/${event.id}") },
                                    modifier = Modifier.weight(1f)
                                )

                                SecondaryButton(
                                    text = if (currentStatus.equals("published", ignoreCase = true)) "Draft" else "Publish",
                                    icon = Icons.Default.Publish,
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
                                    modifier = Modifier.weight(1.3f)
                                )

                                DangerButton(
                                    text = "Delete",
                                    icon = Icons.Default.Delete,
                                    onClick = {
                                        if (bookings.isNotEmpty()) {
                                            Toast.makeText(context, "Cannot delete event: Attendees have already booked tickets. You can set it to Draft instead.", Toast.LENGTH_LONG).show()
                                        } else {
                                            showDeleteDialog = true
                                        }
                                    }
                                )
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
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Analytics,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Event Analytics",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatCard(
                                    title = "Booked",
                                    value = "$bookedCount",
                                    icon = Icons.Default.ConfirmationNumber,
                                    modifier = Modifier.weight(1f)
                                )

                                StatCard(
                                    title = "Tickets Left",
                                    value = "$ticketsLeft",
                                    icon = Icons.Default.EventSeat,
                                    modifier = Modifier.weight(1f)
                                )

                                StatCard(
                                    title = "Revenue",
                                    value = "${totalRevenue.toInt()} ETB",
                                    icon = Icons.Default.AttachMoney,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // --- TICKET & QR CODE VERIFICATION TOOL ---
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Verify Attendee QR Code",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Enter Booking ID or scan QR code value to verify attendee entry.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            AppTextField(
                                value = inputCode,
                                onValueChange = {
                                    inputCode = it
                                    verificationResult = null
                                },
                                label = "Booking ID / Ticket Number",
                                placeholder = "e.g. EP-4921",
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            eventViewModel.verifyBookingTicket(inputCode, event.id, event.title) { success, _, message ->
                                                verificationResult = Pair(success, message)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Verify",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PrimaryButton(
                                    text = "Camera Scanner",
                                    icon = Icons.Default.CameraAlt,
                                    onClick = { navController.navigate("qr_scanner?eventId=${event.id}") },
                                    modifier = Modifier.weight(1f)
                                )

                                SecondaryButton(
                                    text = "Manual Verify",
                                    icon = Icons.Default.QrCode,
                                    onClick = {
                                        eventViewModel.verifyBookingTicket(inputCode, event.id, event.title) { success, _, message ->
                                            verificationResult = Pair(success, message)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            verificationResult?.let { (success, message) ->
                                Spacer(modifier = Modifier.height(12.dp))
                                StatusBadge(status = if (success) "approved" else "rejected")
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (success) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                // --- BOOK TICKET BUTTON (ONLY FOR ATTENDEES) ---
                if (!isOrganizer) {
                    PrimaryButton(
                        text = if (hasAlreadyBooked) stringResource(R.string.ticket_already_booked) else stringResource(R.string.book_ticket_now),
                        enabled = !hasAlreadyBooked,
                        onClick = {
                            if (authViewModel.isUserLoggedIn()) {
                                if (!hasAlreadyBooked) {
                                    val encodedId = Uri.encode(event.id)
                                    val encodedTitle = Uri.encode(event.title)
                                    val encodedPrice = Uri.encode(event.price)
                                    val encodedDate = Uri.encode(event.date)
                                    val encodedTime = Uri.encode(event.time)
                                    navController.navigate("payment/$encodedId/$encodedTitle/$encodedPrice/$encodedDate?eventTime=$encodedTime")
                                } else {
                                    Toast.makeText(context, "You have already booked this event", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                navController.navigate("login")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}
