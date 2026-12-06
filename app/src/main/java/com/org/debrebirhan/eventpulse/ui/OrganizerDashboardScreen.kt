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
import androidx.lifecycle.viewmodel.compose.viewModel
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
    onEventClick: (String) -> Unit
) {
    val eventPulseOrange = Color(0xFFD35400)
    val eventsList = eventViewModel.events.value
    val isLoading = eventViewModel.isFetching.value
    val userData by authViewModel.userData.collectAsState()

    val isSubscribed = userData?.get("isSubscribed") as? Boolean ?: false
    val currentUserId = authViewModel.currentUserId ?: ""
    val myCreatedEventsCount = remember(eventsList, currentUserId) {
        eventsList.count { it.organizerId == currentUserId }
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
                title = { Text("Organizer Dashboard", color = Color.White, fontWeight = FontWeight.Bold) },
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
                    Text(text = "Welcome Back, Organizer!", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Manage and Monitor Your Events", fontSize = 16.sp, color = Color.Gray)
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
                                Text("Subscribe", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                                Text("Loading your events...", color = Color.Gray)
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Event, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(64.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("No events created yet", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = onCreateEvent,
                                    colors = ButtonDefaults.buttonColors(containerColor = eventPulseOrange)
                                ) {
                                    Text("Create Event", color = Color.White)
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
                            Text(text = "Your Events", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Refresh",
                                color = eventPulseOrange,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { eventViewModel.fetchEvents() }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(eventsList) { event ->
                                FeaturedEventItem(event = event, onClick = { onEventClick(event.id) })
                            }
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Categories", fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
