package com.org.debrebirhan.eventpulse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel
import com.org.debrebirhan.eventpulse.data.Event

// ---------------- CATEGORY MODEL ----------------
data class EventCategory(
    val name: String,
    val icon: ImageVector,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    authViewModel: AuthViewModel,
    eventViewModel: EventViewModel = viewModel(),
    navController: NavController,
    onLogout: () -> Unit,
    onEventClick: (String) -> Unit,
    onAddEventClick: () -> Unit
) {

    val eventsList = eventViewModel.events.value
    val isLoading = eventViewModel.isFetching.value

    val userMap by authViewModel.userData.collectAsState()
    val userName = userMap?.get("fullName")?.toString() ?: ""
    val isLoggedIn = authViewModel.isUserLoggedIn()

    LaunchedEffect(Unit) {
        eventViewModel.fetchEvents()
    }

    val categories = listOf(
        EventCategory("Concerts", Icons.Default.MusicNote, MaterialTheme.colorScheme.secondary),
        EventCategory("Culture", Icons.Default.Public, MaterialTheme.colorScheme.secondary),
        EventCategory("Seminars", Icons.Default.School, MaterialTheme.colorScheme.secondary),
        EventCategory("Festivals", Icons.Default.Celebration, MaterialTheme.colorScheme.secondary),
        EventCategory("Sports", Icons.Default.SportsSoccer, MaterialTheme.colorScheme.secondary),
        EventCategory("Exhibitions", Icons.Default.TheaterComedy, MaterialTheme.colorScheme.secondary)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.app_name), 
                        color = MaterialTheme.colorScheme.onPrimary, 
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary),
                actions = {
                    if (isLoggedIn) {
                        IconButton(onClick = {
                            authViewModel.logout()
                            onLogout()
                        }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Logout",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else {
                        TextButton(onClick = { navController.navigate("login") }) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.signup),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->

        if (eventsList.isEmpty()) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.loading_events), 
                            color = MaterialTheme.colorScheme.onSurfaceVariant, 
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.EventBusy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.no_events_found), 
                            style = MaterialTheme.typography.titleLarge, 
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.check_back_later), 
                            style = MaterialTheme.typography.bodyMedium, 
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { eventViewModel.fetchEvents() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.refresh_feed), color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {

                item {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (isLoggedIn && userName.isNotEmpty()) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.welcome_user, userName) else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.welcome_to_event_pulse),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isLoggedIn) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.discover_amazing_events) else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.signup_to_book),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // --- HERO EVENT BANNER ---
                eventsList.firstOrNull()?.let { topEvent ->
                    item {
                        HeroEventBanner(event = topEvent, onClick = { onEventClick(topEvent.id) })
                    }
                }

                item {
                    Column {
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.featured_events),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(eventsList.take(5)) { event ->
                                FeaturedEventItem(
                                    event = event,
                                    onClick = { onEventClick(event.id) }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.padding(top = 8.dp)) {

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.categories), 
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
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

@Composable
fun HeroEventBanner(event: Event, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(horizontal = 16.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = event.imageUrl.ifEmpty { "https://via.placeholder.com/600x300?text=Featured+Event" },
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.featured_hero),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = event.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${event.date} • ${event.time}",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryItem(category: EventCategory, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(8.dp).clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.size(65.dp).clip(CircleShape).background(category.color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = category.name,
                tint = category.color,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = category.name, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun FeaturedEventItem(event: Event, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(260.dp).height(330.dp).clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column {
            Box {
                AsyncImage(
                    model = event.imageUrl.ifEmpty { "https://via.placeholder.com/400x250?text=Event" },
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    modifier = Modifier.padding(8.dp).align(Alignment.TopEnd),
                    shape = RoundedCornerShape(6.dp),
                    color = when (event.status.lowercase()) {
                        "published", "approved" -> Color(0xFF10B981) // Emerald
                        "draft" -> Color(0xFF64748B) // Slate
                        "rejected" -> MaterialTheme.colorScheme.error
                        else -> Color(0xFFF59E0B) // Amber
                    }
                ) {
                    Text(
                        text = event.status.replaceFirstChar { it.uppercase() },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${event.date} • ${event.time}", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = event.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(event.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.view_detail), color = MaterialTheme.colorScheme.onPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}
