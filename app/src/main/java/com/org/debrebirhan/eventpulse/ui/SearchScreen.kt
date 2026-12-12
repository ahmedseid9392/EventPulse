package com.org.debrebirhan.eventpulse.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    navController: NavController,
    authViewModel: AuthViewModel,
    eventViewModel: EventViewModel,
    onLogout: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val userMap by authViewModel.userData.collectAsState()
    val userRole = userMap?.get("role")?.toString() ?: "Attendee"
    val currentUserId = authViewModel.currentUserId ?: ""
    val isOrganizer = userRole == "Organizer"

    LaunchedEffect(isOrganizer, currentUserId) {
        if (isOrganizer && currentUserId.isNotEmpty()) {
            eventViewModel.fetchOrganizerEvents(currentUserId)
        } else {
            eventViewModel.fetchEvents()
        }
    }

    val sourceEvents = if (isOrganizer) eventViewModel.organizerEvents.value else eventViewModel.events.value

    val filteredEvents = sourceEvents.filter {
        searchQuery.isBlank() ||
                it.title.contains(searchQuery.trim(), ignoreCase = true) ||
                it.description.contains(searchQuery.trim(), ignoreCase = true) ||
                it.location.contains(searchQuery.trim(), ignoreCase = true) ||
                it.category.contains(searchQuery.trim(), ignoreCase = true)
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
                    IconButton(onClick = {
                        onLogout()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isOrganizer) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.search_your_events) else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.explore_search_events),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(if (isOrganizer) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.search_organizer_hint) else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.search_hint))
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        singleLine = true
                    )
                }
            }

            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isOrganizer) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.your_events_count, filteredEvents.size) else if (searchQuery.isEmpty()) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.all_events) else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.search_results_count, filteredEvents.size),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (searchQuery.isNotEmpty()) {
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.clear),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.clickable { searchQuery = "" }
                            )
                        }
                    }

                    if (filteredEvents.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isOrganizer) androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.no_matching_events_organizer) else androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.no_matching_events),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(filteredEvents) { event ->
                                FeaturedEventItem(event = event, onClick = { navController.navigate("detail/${event.id}") })
                            }
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.filter_by_category),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        categories.chunked(3).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                rowItems.forEach { category ->
                                    CategoryItem(category = category) {
                                        searchQuery = category.name
                                        if (isOrganizer && currentUserId.isNotEmpty()) {
                                            eventViewModel.fetchOrganizerEvents(currentUserId)
                                        } else {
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
