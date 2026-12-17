package com.org.debrebirhan.eventpulse.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.navigation.BottomNavItem
import com.org.debrebirhan.eventpulse.ui.components.*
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
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val userMap by authViewModel.userData.collectAsState()
    val userRole = userMap?.get("role")?.toString() ?: "Attendee"
    val profileImageUrl = userMap?.get("profileImageUrl")?.toString() ?: userMap?.get("photoUrl")?.toString()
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
        (isOrganizer || isDateNotInPast(it.date)) &&
        (searchQuery.isBlank() ||
                it.title.contains(searchQuery.trim(), ignoreCase = true) ||
                it.description.contains(searchQuery.trim(), ignoreCase = true) ||
                it.location.contains(searchQuery.trim(), ignoreCase = true) ||
                it.category.contains(searchQuery.trim(), ignoreCase = true))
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
                onNotificationClick = {
                    Toast.makeText(context, "Notifications active", Toast.LENGTH_SHORT).show()
                }
            )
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
                        text = if (isOrganizer) stringResource(R.string.search_your_events) else stringResource(R.string.explore_search_events),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AppTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = stringResource(R.string.search),
                        placeholder = if (isOrganizer) stringResource(R.string.search_organizer_hint) else stringResource(R.string.search_hint),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    )
                }
            }

            item {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isOrganizer) stringResource(R.string.your_events_count, filteredEvents.size) else if (searchQuery.isEmpty()) stringResource(R.string.all_events) else stringResource(R.string.search_results_count, filteredEvents.size),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                        if (searchQuery.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.clear),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .padding(8.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (filteredEvents.isEmpty()) {
                        EmptyState(
                            title = if (isOrganizer) stringResource(R.string.no_matching_events_organizer) else stringResource(R.string.no_matching_events),
                            subtitle = stringResource(R.string.check_back_later),
                            icon = Icons.Default.SearchOff
                        )
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(filteredEvents) { event ->
                                FeaturedEventCard(
                                    event = event,
                                    onClick = { navController.navigate("detail/${event.id}") }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = stringResource(R.string.filter_by_category),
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
