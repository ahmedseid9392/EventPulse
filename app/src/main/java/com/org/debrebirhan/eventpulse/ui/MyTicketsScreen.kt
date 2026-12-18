package com.org.debrebirhan.eventpulse.ui

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.data.Booking
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.navigation.BottomNavItem
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel
import java.io.File
import java.io.FileOutputStream

fun generateQRCode(content: String): Bitmap? {
    return try {
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 512, 512)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        for (x in 0 until width) {
            for (y in 0 until height) {
                bitmap.setPixel(
                    x,
                    y,
                    if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                )
            }
        }
        bitmap
    } catch (e: Exception) {
        null
    }
}

fun saveTicketAsImage(context: Context, eventName: String, ticketId: String) {
    val width = 1000
    val height = 500
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.color = android.graphics.Color.WHITE
    canvas.drawRoundRect(RectF(0f, 0f, 650f, 500f), 40f, 40f, paint)

    paint.color = android.graphics.Color.parseColor("#B84700")
    canvas.drawRoundRect(RectF(650f, 0f, 1000f, 500f), 40f, 40f, paint)
    canvas.drawRect(650f, 0f, 680f, 500f, paint)

    paint.color = android.graphics.Color.BLACK
    paint.textSize = 45f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText(eventName, 60f, 90f, paint)

    generateQRCode("Ticket:$ticketId")?.let {
        val scaledQr = Bitmap.createScaledBitmap(it, 220, 220, false)
        canvas.drawBitmap(scaledQr, 60f, 140f, paint)
    }

    paint.color = android.graphics.Color.WHITE
    paint.textSize = 35f
    paint.textAlign = Paint.Align.CENTER
    canvas.drawText("HAHUEVENTS PASS", 825f, 220f, paint)

    try {
        val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val file = File(directory, "HahuEvents_${eventName.replace(" ", "_")}.jpg")
        val out = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
        out.flush()
        out.close()

        context.sendBroadcast(Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(file)))
        Toast.makeText(context, context.getString(R.string.digital_ticket_saved), Toast.LENGTH_LONG).show()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        context.startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/jpeg")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (e: Exception) {
        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyTicketsScreen(
    navController: NavController,
    eventViewModel: EventViewModel,
    authViewModel: AuthViewModel
) {
    val eventsList by eventViewModel.events
    val myTickets by eventViewModel.myTickets
    val userId = authViewModel.currentUserId ?: ""
    val context = LocalContext.current

    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            eventViewModel.fetchMyTickets(userId, context)
            eventViewModel.fetchEvents(context)
        }
    }

    var ticketToDelete by remember { mutableStateOf<Booking?>(null) }

    if (ticketToDelete != null) {
        ConfirmDialog(
            title = "Delete Ticket Pass",
            message = "Are you sure you want to delete your ticket pass for '${ticketToDelete?.eventTitle}'? This action cannot be undone.",
            confirmText = "Delete Pass",
            cancelText = stringResource(R.string.cancel),
            isDanger = true,
            onConfirm = {
                val ticket = ticketToDelete
                ticketToDelete = null
                if (ticket != null) {
                    eventViewModel.deleteTicket(ticket.bookingId)
                    Toast.makeText(context, context.getString(R.string.ticket_deleted), Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { ticketToDelete = null }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.my_digital_tickets),
                onBackClick = {
                    navController.navigate(BottomNavItem.Home.route) {
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNotificationClick = { navController.navigate("notifications") }
            )
        }
    ) { padding ->
        if (myTickets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    title = stringResource(R.string.no_tickets_booked_yet),
                    subtitle = stringResource(R.string.explore_and_book_passes),
                    icon = Icons.Default.ConfirmationNumber
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(myTickets) { ticket ->
                    TicketItem(
                        ticket = ticket,
                        eventsList = eventsList,
                        onDelete = {
                            ticketToDelete = ticket
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TicketItem(
    ticket: Booking,
    eventsList: List<Event> = emptyList(),
    onDelete: () -> Unit
) {
    val context = LocalContext.current

    val liveEvent = remember(eventsList, ticket.eventId) {
        eventsList.find { it.id == ticket.eventId }
    }
    val displayTitle = liveEvent?.title?.ifBlank { null } ?: ticket.eventTitle
    val displayDate = liveEvent?.date?.ifBlank { null } ?: ticket.eventDate
    val displayLocation = liveEvent?.location?.ifBlank { null } ?: ticket.eventLocation

    val priceNum = ticket.price.toDoubleOrNull() ?: 0.0
    val displayPrice = if (priceNum == 0.0 || ticket.price == "0") "Free" else "${ticket.price} ETB"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(status = if (ticket.checkedIn) "checked in" else "active")

                    if (ticket.isOfflineCached) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "OFFLINE CACHED",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
                Text(
                    text = displayPrice,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = displayDate,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = displayLocation,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // QR code box - black on pure white container per exception rules
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(8.dp)
                ) {
                    val qrBitmap = remember(ticket.bookingId) {
                        generateQRCode("Ticket:${ticket.bookingId}")
                    }
                    qrBitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "Ticket QR Code",
                            modifier = Modifier.size(100.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Ticket ID",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = ticket.bookingId.take(8).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton(
                            text = stringResource(R.string.save),
                            icon = Icons.Default.Download,
                            onClick = { saveTicketAsImage(context, ticket.eventTitle, ticket.bookingId) }
                        )

                        DangerButton(
                            text = stringResource(R.string.delete),
                            icon = Icons.Default.Delete,
                            onClick = onDelete
                        )
                    }
                }
            }
        }
    }
}
