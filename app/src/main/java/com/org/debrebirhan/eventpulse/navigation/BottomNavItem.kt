package com.org.debrebirhan.eventpulse.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*

import com.org.debrebirhan.eventpulse.R

sealed class BottomNavItem(
    val route: String,
    val titleResId: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object Home : BottomNavItem("home", R.string.home, Icons.Default.Home)
    object Search : BottomNavItem("search", R.string.search, Icons.Default.Search)
    object Tickets : BottomNavItem("tickets", R.string.tickets, Icons.Default.ConfirmationNumber)
    object Profile : BottomNavItem("profile", R.string.profile, Icons.Default.Person)
}