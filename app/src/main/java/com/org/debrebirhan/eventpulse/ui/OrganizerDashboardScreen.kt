package com.org.debrebirhan.eventpulse.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizerDashboardScreen(
    eventViewModel: EventViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    onLogout: () -> Unit,
    onCreateEvent: () -> Unit,
    onSubscribe: () -> Unit,
    onEventClick: (String) -> Unit,
    onEditEvent: (String) -> Unit,
    onOpenScanner: (String?) -> Unit = {}
) {
    val eventPulseOrange = Color(0xFFD35400)
    val context = LocalContext.current
    val userData by authViewModel.userData.collectAsState()

    val isSubscribed = userData?.get("isSubscribed") as? Boolean ?: false
    val currentUserId = authViewModel.currentUserId ?: ""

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

    if (eventToDelete != null) {
        AlertDialog(
            onDismissRequest = { eventToDelete = null },
            title = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.delete_event_title)) },
            text = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.delete_event_message, eventToDelete?.title ?: "")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val event = eventToDelete
                        eventToDelete = null
                        if (event != null) {
                            eventViewModel.deleteEvent(
                                eventId = event.id,
                                organizerId = currentUserId,
                                onSuccess = {
                                    Toast.makeText(context, context.getString(com.org.debrebirhan.eventpulse.R.string.event_deleted), Toast.LENGTH_SHORT).show()
                                },
                                onError = { error ->
                                    Toast.makeText(context, context.getString(com.org.debrebirhan.eventpulse.R.string.could_not_delete_event, error), Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.delete), color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { eventToDelete = null }) {
                    Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.cancel))
                }
            }
        )
    }

    val categories = listOf(
        EventCategory("Concerts", Icons.Default.MusicNote, Color(0xFFE74C3C)),
        EventCategory("Culture", Icons.Default.Public, Color(0xFFF39C12)),
        EventCategory("Seminars", Icons.Default.School, Color(0xFF3498DB)),
        EventCategory("Festivals", Icons.Default.Celebration, Color(0xFF9B59B6)),
        EventCategory("Sports", Icons.Default.SportsSoccer, Color(0xFF27AE60)),
        EventCategory("Exhibitions", Icons.Default.TheaterComedy, Color(0xFF34495E))
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.organizer_dashboard), color = Color.White, fontWeight = FontWeight.Bold) },
                actions = {
                    if (isSubscribed) {
                        Surface(
                            color = Color(0xFF2E7D32),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                "PRO MEMBER",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        IconButton(onClick = onSubscribe) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = "Subscribe", tint = Color.Yellow)
                        }
                    }
                    IconButton(onClick = { onOpenScanner(null) }) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR Code", tint = Color.White)
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = eventPulseOrange)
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
                containerColor = eventPulseOrange,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Event", tint = Color.White)
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.welcome_back_organizer), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.manage_monitor_events), fontSize = 16.sp, color = Color.Gray)
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.total), fontSize = 12.sp, color = Color.Gray)
                                Text("$myCreatedEventsCount", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = eventPulseOrange)
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.published), fontSize = 12.sp, color = Color.Gray)
                                Text("$publishedCount", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.drafts), fontSize = 12.sp, color = Color.Gray)
                                Text("$draftCount", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF39C12))
                            }
                        }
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
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E88E5)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.scan_attendee_tickets), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.live_camera_scanner), color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White)
                    }
                }
            }

            // Subscription Banner for non-subscribed users or users near/at quota limit
            if (!isSubscribed) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (myCreatedEventsCount >= 3) Color(0xFFFFF3E0) else Color(0xFFF5F5F5)
                        ),
                        shape = RoundedCornerShape(14.dp),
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
                                    text = if (myCreatedEventsCount >= 3) "Free Event Limit Reached ($myCreatedEventsCount/3)" else "Free Event Usage ($myCreatedEventsCount/3)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (myCreatedEventsCount >= 3) eventPulseOrange else Color.Black
                                )
                                Text(
                                    text = "Subscribe to Organizer Pro via Chapa for 500 ETB to post unlimited events.",
                                    fontSize = 12.sp,
                                    color = Color.DarkGray
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onSubscribe,
                                colors = ButtonDefaults.buttonColors(containerColor = eventPulseOrange),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.subscribe), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (eventsList.isEmpty()) {
                item {
                    if (isLoading) {
                        Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = eventPulseOrange)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.loading_your_events), color = Color.Gray)
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Event, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(64.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.no_events_created_yet), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = onCreateEvent,
                                    colors = ButtonDefaults.buttonColors(containerColor = eventPulseOrange)
                                ) {
                                    Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.create_event), color = Color.White)
                                }
                            }
                        }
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
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.your_events), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Refresh",
                                color = eventPulseOrange,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    if (currentUserId.isNotEmpty()) {
                                        eventViewModel.fetchOrganizerEvents(currentUserId)
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(eventsList) { event ->
                                Column(modifier = Modifier.width(260.dp)) {
                                    FeaturedEventItem(event = event, onClick = { onEventClick(event.id) })
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        TextButton(onClick = {
                                            if (event.id.isNotBlank()) {
                                                onEditEvent(event.id)
                                            } else {
                                                Toast.makeText(context, "Invalid event ID", Toast.LENGTH_SHORT).show()
                                            }
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.edit))
                                        }
                                        TextButton(onClick = { eventToDelete = event }) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.delete), color = Color.Red)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.categories), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                            categories.chunked(3).forEach { rowItems ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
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
