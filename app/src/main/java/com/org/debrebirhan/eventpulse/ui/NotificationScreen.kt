package com.org.debrebirhan.eventpulse.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.org.debrebirhan.eventpulse.data.AppNotification
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel

private fun getNotificationIcon(type: String, userRole: String): ImageVector {
    return when (type.uppercase()) {
        "REMINDER" -> Icons.Default.CalendarToday
        "APPROVAL" -> Icons.Default.VerifiedUser
        "TICKET" -> Icons.Default.ConfirmationNumber
        "EVENT_UPDATE", "UPDATE" -> Icons.Default.Info
        else -> if (userRole == "Organizer") Icons.Default.VerifiedUser else Icons.Default.Notifications
    }
}

private fun formatTimestampAgo(timestampMs: Long): String {
    if (timestampMs <= 0) return "Just now"
    val diff = System.currentTimeMillis() - timestampMs
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        days > 0 -> "$days day${if (days > 1) "s" else ""} ago"
        hours > 0 -> "$hours hour${if (hours > 1) "s" else ""} ago"
        minutes > 0 -> "$minutes min${if (minutes > 1) "s" else ""} ago"
        else -> "Just now"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    navController: NavController,
    authViewModel: AuthViewModel,
    eventViewModel: EventViewModel,
    onBack: () -> Unit
) {
    val userMap by authViewModel.userData.collectAsState()
    val userRole = userMap?.get("role")?.toString() ?: "Attendee"

    val firestoreNotifications by authViewModel.notifications.collectAsState()

    LaunchedEffect(Unit) {
        authViewModel.fetchUserNotifications()
    }

    // Combine default welcome notifications with real Firestore push/reminder notifications
    val displayList = remember(firestoreNotifications, userRole) {
        if (firestoreNotifications.isNotEmpty()) {
            firestoreNotifications
        } else {
            listOf(
                AppNotification(
                    id = "default_welcome",
                    title = "Welcome to HahuEvents!",
                    message = "Discover, book, and manage exciting events around Debre Birhan.",
                    type = "GENERAL",
                    timestamp = System.currentTimeMillis(),
                    isRead = false
                ),
                AppNotification(
                    id = "default_status",
                    title = if (userRole == "Organizer") "Organizer Account Active" else "Ticket Pass Confirmed",
                    message = if (userRole == "Organizer") "Your organizer account is active. You can publish and manage events." else "Your digital ticket pass will be issued and stored in My Tickets upon booking.",
                    type = if (userRole == "Organizer") "APPROVAL" else "TICKET",
                    timestamp = System.currentTimeMillis() - 7200000L,
                    isRead = false
                ),
                AppNotification(
                    id = "default_reminder",
                    title = "Upcoming Event Reminder",
                    message = "Don't forget to check your active ticket passes for upcoming events.",
                    type = "REMINDER",
                    timestamp = System.currentTimeMillis() - 86400000L,
                    isRead = true
                )
            )
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Notifications",
                onBackClick = onBack,
                actions = {
                    if (displayList.isNotEmpty()) {
                        IconButton(
                            onClick = { authViewModel.clearAllNotifications() },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = "Clear All",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (displayList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    title = "No Notifications",
                    subtitle = "You are all caught up! Updates and event reminders will appear here.",
                    icon = Icons.Default.NotificationsNone
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayList, key = { it.id }) { item ->
                    val iconVector = getNotificationIcon(item.type, userRole)
                    val formattedTime = formatTimestampAgo(item.timestamp)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!item.id.startsWith("default_")) {
                                    authViewModel.markNotificationAsRead(item.id)
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (item.isRead) FontWeight.SemiBold else FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!item.isRead) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                if (!item.id.startsWith("default_")) {
                                                    authViewModel.deleteNotification(item.id)
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Notification",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = item.message,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
