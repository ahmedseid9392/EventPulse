package com.org.debrebirhan.eventpulse.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.org.debrebirhan.eventpulse.navigation.BottomNavItem
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel

data class BottomBarTab(
    val route: String,
    val title: String,
    val icon: ImageVector
)

@Composable
fun EventPulseBottomNavigation(
    navController: NavController,
    eventViewModel: EventViewModel,
    authViewModel: AuthViewModel
) {
    val eventPulseOrange = Color(0xFFD35400)
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    val userMap by authViewModel.userData.collectAsState()
    val userRole = userMap?.get("role")?.toString() ?: "Attendee"

    // Hide Bottom Navigation for Admin
    if (userRole == "admin") return

    val items = if (userRole == "Organizer") {
        listOf(
            BottomBarTab(
                route = "organizer_dashboard",
                title = "Dashboard",
                icon = Icons.Default.Dashboard
            ),
            BottomBarTab(
                route = BottomNavItem.Search.route,
                title = BottomNavItem.Search.title,
                icon = BottomNavItem.Search.icon
            ),
            BottomBarTab(
                route = BottomNavItem.Profile.route,
                title = BottomNavItem.Profile.title,
                icon = BottomNavItem.Profile.icon
            )
        )
    } else {
        listOf(
            BottomBarTab(
                route = BottomNavItem.Home.route,
                title = BottomNavItem.Home.title,
                icon = BottomNavItem.Home.icon
            ),
            BottomBarTab(
                route = BottomNavItem.Search.route,
                title = BottomNavItem.Search.title,
                icon = BottomNavItem.Search.icon
            ),
            BottomBarTab(
                route = BottomNavItem.Tickets.route,
                title = BottomNavItem.Tickets.title,
                icon = BottomNavItem.Tickets.icon
            ),
            BottomBarTab(
                route = BottomNavItem.Profile.route,
                title = BottomNavItem.Profile.title,
                icon = BottomNavItem.Profile.icon
            )
        )
    }

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        items.forEach { item ->
            val isSelected = currentRoute == item.route

            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        modifier = Modifier.size(if (isSelected) 28.dp else 24.dp),
                        tint = if (isSelected) eventPulseOrange else inactiveColor
                    )
                },
                label = {
                    Text(
                        text = item.title,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) eventPulseOrange else inactiveColor
                    )
                },
                selected = isSelected,
                onClick = {
                    if (item.route == BottomNavItem.Home.route) {
                        eventViewModel.fetchEvents()
                    } else if (item.route == "organizer_dashboard") {
                        val currentUserId = authViewModel.currentUserId ?: ""
                        if (currentUserId.isNotEmpty()) {
                            eventViewModel.fetchOrganizerEvents(currentUserId)
                        }
                    }

                    if (currentRoute != item.route) {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = eventPulseOrange.copy(alpha = 0.15f),
                    selectedIconColor = eventPulseOrange,
                    unselectedIconColor = inactiveColor,
                    selectedTextColor = eventPulseOrange,
                    unselectedTextColor = inactiveColor
                )
            )
        }
    }
}
