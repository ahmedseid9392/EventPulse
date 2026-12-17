package com.org.debrebirhan.eventpulse.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.navigation.BottomNavItem
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.ui.theme.IvoryLight
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizerDashboardScreen(
    navController: NavController,
    eventViewModel: EventViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    onLogout: () -> Unit,
    onCreateEvent: () -> Unit,
    onSubscribe: () -> Unit,
    onEventClick: (String) -> Unit,
    onEditEvent: (String) -> Unit,
    onOpenScanner: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val userData by authViewModel.userData.collectAsState()

    val isSubscribed = userData?.get("isSubscribed") as? Boolean ?: false
    val currentUserId = authViewModel.currentUserId ?: ""
    val profileImageUrl = userData?.get("profileImageUrl")?.toString() ?: userData?.get("photoUrl")?.toString()
    val userName = userData?.get("fullName")?.toString() ?: ""

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotEmpty()) {
            eventViewModel.fetchOrganizerEvents(currentUserId)
        }
    }

    val eventsList = eventViewModel.organizerEvents.value
    val isLoading = eventViewModel.isFetching.value

    val myCreatedEventsCount = eventsList.size
    val publishedCount = eventsList.count {
        it.status.equals("published", ignoreCase = true) ||
                it.status.equals("approved", ignoreCase = true)
    }
    val draftCount = eventsList.count { it.status.equals("draft", ignoreCase = true) }
    var eventToDelete by remember { mutableStateOf<Event?>(null) }

    val notificationsList by authViewModel.notifications.collectAsState()
    val hasUnread = remember(notificationsList) { notificationsList.any { !it.isRead } }

    LaunchedEffect(Unit) {
        authViewModel.fetchUserNotifications()
    }

    if (eventToDelete != null) {
        val isUpcoming = isDateNotInPast(eventToDelete?.date ?: "")
        val hasActiveBookings = (eventToDelete?.bookedCount ?: 0) > 0
        val isBlocked = isUpcoming && hasActiveBookings

        ConfirmDialog(
            title = if (isBlocked) "Cannot Delete Active Event" else stringResource(R.string.delete_event_title),
            message = when {
                isBlocked -> "This upcoming event has active attendee bookings (${eventToDelete?.bookedCount} booked ticket(s)). Active events cannot be deleted until completed."
                !isUpcoming && hasActiveBookings -> "This event has passed. Are you sure you want to delete this completed event record (${eventToDelete?.title})?"
                else -> stringResource(R.string.delete_event_message, eventToDelete?.title ?: "")
            },
            confirmText = if (isBlocked) "OK" else stringResource(R.string.delete),
            cancelText = if (isBlocked) null else stringResource(R.string.cancel),
            isDanger = !isBlocked,
            onConfirm = {
                val event = eventToDelete
                eventToDelete = null
                if (event != null && !isBlocked) {
                    eventViewModel.deleteEvent(
                        eventId = event.id,
                        organizerId = currentUserId,
                        onSuccess = {
                            Toast.makeText(context, context.getString(R.string.event_deleted), Toast.LENGTH_SHORT).show()
                        },
                        onError = { error ->
                            Toast.makeText(context, context.getString(R.string.could_not_delete_event, error), Toast.LENGTH_LONG).show()
                        }
                    )
                }
            },
            onDismiss = { eventToDelete = null }
        )
    }

    val categories = listOf(
        EventCategory("Concerts", Icons.Default.MusicNote),
        EventCategory("Culture", Icons.Default.Public),
        EventCategory("Seminars", Icons.Default.School),
        EventCategory("Festivals", Icons.Default.Celebration),
        EventCategory("Sports", Icons.Default.SportsSoccer),
        EventCategory("Exhibitions", Icons.Default.TheaterComedy)
    )

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.app_name),
                profileImageUrl = profileImageUrl,
                onProfileClick = { navController.navigate(BottomNavItem.Profile.route) },
                onNotificationClick = { navController.navigate("notifications") },
                hasUnreadNotifications = hasUnread,
                actions = {
                    if (isSubscribed) {
                        IconButton(
                            onClick = {},
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.WorkspacePremium,
                                contentDescription = "Pro Member",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onSubscribe,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = "Subscribe", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(
                        onClick = { onOpenScanner(null) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR Code", tint = IvoryLight)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (myCreatedEventsCount >= 3 && !isSubscribed) {
                        onSubscribe()
                    } else {
                        onCreateEvent()
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Event", modifier = Modifier.size(24.dp))
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = if (userName.isNotEmpty()) "Welcome, $userName!" else stringResource(R.string.welcome_back_organizer),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatCard(
                            title = stringResource(R.string.total),
                            value = "$myCreatedEventsCount",
                            icon = Icons.Default.Event,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = stringResource(R.string.published),
                            value = "$publishedCount",
                            icon = Icons.Default.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = stringResource(R.string.drafts),
                            value = "$draftCount",
                            icon = Icons.Default.EditNote,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick QR Scanner Action Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenScanner(null) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.scan_attendee_tickets),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.live_camera_scanner),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Subscription Banner
            if (!isSubscribed) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (myCreatedEventsCount >= 3) "Free Limit Reached ($myCreatedEventsCount/3)" else "Free Event Limit ($myCreatedEventsCount/3)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Subscribe to Organizer Pro for 500 ETB/mo to post unlimited events.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            PrimaryButton(
                                text = stringResource(R.string.subscribe),
                                onClick = onSubscribe,
                                modifier = Modifier.height(44.dp)
                            )
                        }
                    }
                }
            }

            if (eventsList.isEmpty()) {
                item {
                    if (isLoading) {
                        LoadingState()
                    } else {
                        EmptyState(
                            title = stringResource(R.string.no_events_created_yet),
                            subtitle = "Start creating events for your attendees.",
                            icon = Icons.Default.Event,
                            actionButton = {
                                PrimaryButton(
                                    text = stringResource(R.string.create_event),
                                    onClick = onCreateEvent
                                )
                            }
                        )
                    }
                }
            } else {
                eventsList.firstOrNull()?.let { topEvent ->
                    item {
                        HeroEventBanner(event = topEvent, onClick = { onEventClick(topEvent.id) })
                    }
                }

                item {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.your_events),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                            Text(
                                text = "Refresh",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.clickable {
                                    if (currentUserId.isNotEmpty()) {
                                        eventViewModel.fetchOrganizerEvents(currentUserId)
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(eventsList) { event ->
                                Column(modifier = Modifier.width(280.dp)) {
                                    FeaturedEventCard(event = event, onClick = { onEventClick(event.id) })
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Edit Icon Button Only
                                        IconButton(
                                            onClick = {
                                                if (event.id.isNotBlank()) {
                                                    onEditEvent(event.id)
                                                } else {
                                                    Toast.makeText(context, "Invalid event ID", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit Event",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Publish/Draft Icon Button Only
                                        val isPublished = event.status.equals("published", ignoreCase = true) || event.status.equals("approved", ignoreCase = true)
                                        IconButton(
                                            onClick = {
                                                val nextStatus = if (isPublished) "draft" else "published"
                                                val updatedEvent = event.copy(status = nextStatus)
                                                eventViewModel.updateEvent(
                                                    event = updatedEvent,
                                                    onSuccess = {
                                                        Toast.makeText(context, "Status set to ${nextStatus.uppercase()}", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onError = {
                                                        Toast.makeText(context, "Failed to change status", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Icon(
                                                imageVector = if (isPublished) Icons.Default.EditNote else Icons.Default.Publish,
                                                contentDescription = if (isPublished) "Set to Draft" else "Publish Event",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Delete Icon Button Only
                                        IconButton(
                                            onClick = { eventToDelete = event },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Event",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = stringResource(R.string.categories),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            categories.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    rowItems.forEach { category ->
                                        CategoryItem(category = category) {
                                            eventViewModel.fetchEventsByCategory(category.name)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
