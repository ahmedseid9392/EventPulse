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

    val eventColor = Color(0xFFD35400)

    val eventsList = eventViewModel.events.value
    val isLoading = eventViewModel.isFetching.value

    val userMap by authViewModel.userData.collectAsState()
    val userName = userMap?.get("fullName")?.toString() ?: ""
    val isLoggedIn = authViewModel.isUserLoggedIn()

    LaunchedEffect(Unit) {
        eventViewModel.fetchEvents()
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
                title = {
                    Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.app_name), color = Color.White, fontWeight = FontWeight.Bold)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = eventColor),
                actions = {
                    if (isLoggedIn) {
                        IconButton(onClick = {
                            authViewModel.logout()
                            onLogout()
                        }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Logout",
                                tint = Color.White
                            )
                        }
                    } else {
                        TextButton(onClick = { navController.navigate("login") }) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.signup),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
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
                        CircularProgressIndicator(color = eventColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.loading_events), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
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
                        Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.no_events_found), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.check_back_later), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { eventViewModel.fetchEvents() },
                            colors = ButtonDefaults.buttonColors(containerColor = eventColor)
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.refresh_feed), color = Color.White)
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
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isLoggedIn) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.discover_amazing_events) else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.signup_to_book),
                            fontSize = 16.sp,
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
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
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
                            Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.categories), fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
    val eventColor = Color(0xFFD35400)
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
                    color = eventColor
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.featured_hero),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = event.title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${event.date} • ${event.time}",
                        color = Color.LightGray,
                        fontSize = 13.sp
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
        Text(text = category.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun FeaturedEventItem(event: Event, onClick: () -> Unit) {
    val eventColor = Color(0xFFD35400)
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
                        "published", "approved" -> Color(0xFF27AE60)
                        "draft" -> Color(0xFF7F8C8D)
                        "rejected" -> Color(0xFFE74C3C)
                        else -> Color(0xFFF39C12)
                    }
                ) {
                    Text(
                        text = event.status.replaceFirstChar { it.uppercase() },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(12.dp), tint = eventColor)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${event.date} • ${event.time}", color = eventColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = event.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(event.location, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = eventColor)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.view_detail), color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
}
