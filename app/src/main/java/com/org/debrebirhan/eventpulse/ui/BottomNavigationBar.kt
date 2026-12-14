package com.org.debrebirhan.eventpulse.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.navigation.BottomNavItem
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel

data class BottomBarTab(
    val route: String,
    val titleResId: Int,
    val icon: ImageVector
)

@Composable
fun EventPulseBottomNavigation(
    navController: NavController,
    eventViewModel: EventViewModel,
    authViewModel: AuthViewModel
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    val userMap by authViewModel.userData.collectAsState()
    val userRole = userMap?.get("role")?.toString() ?: "Attendee"

    // Hide Bottom Navigation for Admin
    if (userRole == "admin") return

    val items = if (userRole == "Organizer") {
        listOf(
            BottomBarTab(
                route = "organizer_dashboard",
                titleResId = R.string.dashboard,
                icon = Icons.Default.Dashboard
            ),
            BottomBarTab(
                route = BottomNavItem.Search.route,
                titleResId = BottomNavItem.Search.titleResId,
                icon = BottomNavItem.Search.icon
            ),
            BottomBarTab(
                route = BottomNavItem.Profile.route,
                titleResId = BottomNavItem.Profile.titleResId,
                icon = BottomNavItem.Profile.icon
            )
        )
    } else {
        listOf(
            BottomBarTab(
                route = BottomNavItem.Home.route,
                titleResId = BottomNavItem.Home.titleResId,
                icon = BottomNavItem.Home.icon
            ),
            BottomBarTab(
                route = BottomNavItem.Search.route,
                titleResId = BottomNavItem.Search.titleResId,
                icon = BottomNavItem.Search.icon
            ),
            BottomBarTab(
                route = BottomNavItem.Tickets.route,
                titleResId = BottomNavItem.Tickets.titleResId,
                icon = BottomNavItem.Tickets.icon
            ),
            BottomBarTab(
                route = BottomNavItem.Profile.route,
                titleResId = BottomNavItem.Profile.titleResId,
                icon = BottomNavItem.Profile.icon
            )
        )
    }

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        items.forEach { item ->
            val isSelected = currentRoute == item.route

            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.titleResId),
                        modifier = Modifier.size(24.dp),
                        tint = if (isSelected) activeColor else inactiveColor
                    )
                },
                label = {
                    Text(
                        text = stringResource(item.titleResId),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) activeColor else inactiveColor
                    )
                },
                selected = isSelected,
                onClick = {
                    if (item.route == BottomNavItem.Home.route) {
                        eventViewModel.fetchEvents()
                        if (currentRoute != BottomNavItem.Home.route) {
                            navController.navigate(BottomNavItem.Home.route) {
                                popUpTo(BottomNavItem.Home.route) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }
                    } else if (item.route == "organizer_dashboard") {
                        val currentUserId = authViewModel.currentUserId ?: ""
                        if (currentUserId.isNotEmpty()) {
                            eventViewModel.fetchOrganizerEvents(currentUserId)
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
                    } else {
                        if (currentRoute != item.route) {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = activeColor.copy(alpha = 0.12f),
                    selectedIconColor = activeColor,
                    unselectedIconColor = inactiveColor,
                    selectedTextColor = activeColor,
                    unselectedTextColor = inactiveColor
                )
            )
        }
    }
}
