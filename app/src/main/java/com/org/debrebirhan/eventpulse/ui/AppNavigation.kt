package com.org.debrebirhan.eventpulse.ui

import androidx.camera.core.ExperimentalGetImage
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.*
import androidx.navigation.compose.*
import com.org.debrebirhan.eventpulse.navigation.BottomNavItem
import com.org.debrebirhan.eventpulse.ui.components.LoadingState
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel

@ExperimentalGetImage
@Composable
fun AppNavigation(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    eventViewModel: EventViewModel,
    modifier: Modifier = Modifier
) {
    val userData by authViewModel.userData.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val route = currentRoute ?: ""

    val showBottomBar = route.isNotEmpty() &&
            route != "login" &&
            route != "signup" &&
            route != "organizer_waiting" &&
            route != "subscription" &&
            route != "create_event" &&
            !route.startsWith("edit_event") &&
            route != "check_role" &&
            !route.startsWith("payment") &&
            !route.startsWith("qr_scanner") &&
            route != "notifications"

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                EventPulseBottomNavigation(
                    navController = navController,
                    eventViewModel = eventViewModel,
                    authViewModel = authViewModel
                )
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Home.route,
            modifier = modifier.padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { fadeIn(animationSpec = tween(300)) },
            popExitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {

            // ROLE CHECK
            composable("check_role") {
                LaunchedEffect(userData) {
                    if (userData == null) authViewModel.fetchUserProfile()
                    userData?.let { data ->
                        val role = data["role"] as? String
                        val isApproved = data["isApproved"] as? Boolean ?: false
                        when (role) {
                            "admin" -> navController.navigate(BottomNavItem.Home.route) { popUpTo("check_role") { inclusive = true } }
                            "Organizer" -> {
                                if (isApproved) {
                                    navController.navigate("organizer_dashboard") { popUpTo("check_role") { inclusive = true } }
                                } else {
                                    navController.navigate("organizer_waiting") { popUpTo("check_role") { inclusive = true } }
                                }
                            }
                            else -> navController.navigate(BottomNavItem.Home.route) { popUpTo("check_role") { inclusive = true } }
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LoadingState(message = "Checking account status...")
                }
            }

            // LOGIN & SIGNUP
            composable("login") {
                LoginScreen(
                    viewModel = authViewModel,
                    onNavigateToSignUp = { navController.navigate("signup") },
                    onLoginSuccess = { navController.navigate("check_role") { popUpTo("login") { inclusive = true } } }
                )
            }
            composable("signup") {
                SignUpScreen(
                    viewModel = authViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSignUpSuccess = {
                        navController.navigate("check_role") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            // HOME SCREEN
            composable(BottomNavItem.Home.route) {
                HomeScreen(
                    authViewModel = authViewModel,
                    eventViewModel = eventViewModel,
                    navController = navController,
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    },
                    onEventClick = { eventId -> navController.navigate("detail/$eventId") },
                    onAddEventClick = {
                        navController.navigate("create_event")
                    }
                )
            }

            // SEARCH SCREEN
            composable(BottomNavItem.Search.route) {
                SearchScreen(
                    navController = navController,
                    authViewModel = authViewModel,
                    eventViewModel = eventViewModel,
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    }
                )
            }

            // TICKETS
            composable(BottomNavItem.Tickets.route) {
                if (authViewModel.isUserLoggedIn()) {
                    MyTicketsScreen(
                        authViewModel = authViewModel,
                        eventViewModel = eventViewModel,
                        navController = navController
                    )
                } else {
                    LaunchedEffect(Unit) { navController.navigate("login") }
                }
            }

            // PROFILE SCREEN
            composable(BottomNavItem.Profile.route) {
                if (authViewModel.isUserLoggedIn()) {
                    ProfileScreen(
                        navController = navController,
                        authViewModel = authViewModel
                    )
                } else {
                    LaunchedEffect(Unit) {
                        navController.navigate("login")
                    }
                }
            }

            // NOTIFICATIONS SCREEN
            composable("notifications") {
                NotificationScreen(
                    navController = navController,
                    authViewModel = authViewModel,
                    eventViewModel = eventViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            // EVENT DETAIL
            composable("detail/{eventId}") { backStackEntry ->
                val eventId = backStackEntry.arguments?.getString("eventId")
                val approvedEvents by eventViewModel.events
                val orgEvents by eventViewModel.organizerEvents
                val allEvents = (approvedEvents + orgEvents).distinctBy { it.id }
                val event = allEvents.find { it.id == eventId }

                event?.let {
                    EventDetailScreen(
                        event = it,
                        authViewModel = authViewModel,
                        eventViewModel = eventViewModel,
                        navController = navController,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // PAYMENT SCREEN
            composable(
                route = "payment/{eventId}/{eventName}/{price}/{eventDate}?eventTime={eventTime}",
                arguments = listOf(
                    navArgument("eventId") { type = NavType.StringType },
                    navArgument("eventName") { type = NavType.StringType },
                    navArgument("price") { type = NavType.StringType },
                    navArgument("eventDate") { type = NavType.StringType },
                    navArgument("eventTime") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                PaymentScreen(
                    viewModel = authViewModel,
                    eventId = backStackEntry.arguments?.getString("eventId") ?: "",
                    eventName = backStackEntry.arguments?.getString("eventName") ?: "",
                    price = backStackEntry.arguments?.getString("price") ?: "",
                    eventDate = backStackEntry.arguments?.getString("eventDate") ?: "",
                    eventTime = backStackEntry.arguments?.getString("eventTime") ?: "",
                    onBack = { navController.popBackStack() },
                    onPaymentSuccess = {
                        navController.navigate(BottomNavItem.Tickets.route) {
                            popUpTo(BottomNavItem.Home.route) { inclusive = false }
                        }
                    }
                )
            }

            // ORGANIZER WAITING SCREEN
            composable("organizer_waiting") {
                OrganizerWaitingScreen(
                    navController = navController,
                    authViewModel = authViewModel,
                    onApproved = {
                        navController.navigate("organizer_dashboard") {
                            popUpTo("organizer_waiting") { inclusive = true }
                        }
                    },
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    }
                )
            }

            // ORGANIZER DASHBOARD
            composable("organizer_dashboard") {
                val isApproved = userData?.get("isApproved") as? Boolean ?: false
                val role = userData?.get("role") as? String
                if (role == "Organizer" && !isApproved) {
                    LaunchedEffect(Unit) {
                        navController.navigate("organizer_waiting") {
                            popUpTo("organizer_dashboard") { inclusive = true }
                        }
                    }
                } else {
                    OrganizerDashboardScreen(
                        navController = navController,
                        eventViewModel = eventViewModel,
                        authViewModel = authViewModel,
                        onLogout = {
                            authViewModel.logout()
                            navController.navigate("login") { popUpTo(0) { inclusive = true } }
                        },
                        onCreateEvent = { navController.navigate("create_event") },
                        onSubscribe = { navController.navigate("subscription") },
                        onEventClick = { eventId -> navController.navigate("detail/$eventId") },
                        onEditEvent = { eventId -> navController.navigate("edit_event/$eventId") },
                        onOpenScanner = { eventId ->
                            if (eventId.isNullOrBlank()) {
                                navController.navigate("qr_scanner")
                            } else {
                                navController.navigate("qr_scanner?eventId=$eventId")
                            }
                        }
                    )
                }
            }

            // QR SCANNER (ORGANIZER ATTENDEE CHECK-IN)
            composable(
                route = "qr_scanner?eventId={eventId}",
                arguments = listOf(
                    navArgument("eventId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val eventId = backStackEntry.arguments?.getString("eventId")
                QRScannerScreen(
                    eventViewModel = eventViewModel,
                    authViewModel = authViewModel,
                    initialEventId = eventId,
                    onBack = { navController.popBackStack() }
                )
            }

            // SUBSCRIPTION SCREEN
            composable("subscription") {
                SubscriptionScreen(
                    authViewModel = authViewModel,
                    onBack = { navController.popBackStack() },
                    onSubscriptionSuccess = {
                        navController.navigate("organizer_dashboard") {
                            popUpTo("subscription") { inclusive = true }
                        }
                    }
                )
            }

            composable("create_event") {
                CreateEventScreen(
                    authViewModel = authViewModel,
                    eventViewModel = eventViewModel,
                    organizerId = authViewModel.currentUserId ?: "",
                    onBack = { navController.popBackStack() },
                    onSuccess = { navController.popBackStack() },
                    onRequireSubscription = { navController.navigate("subscription") }
                )
            }
            composable("edit_event/{eventId}") { backStackEntry ->
                val eventId = backStackEntry.arguments?.getString("eventId")
                CreateEventScreen(
                    authViewModel = authViewModel,
                    eventViewModel = eventViewModel,
                    organizerId = authViewModel.currentUserId ?: "",
                    eventId = eventId,
                    onBack = { navController.popBackStack() },
                    onSuccess = { navController.popBackStack() },
                    onRequireSubscription = { navController.navigate("subscription") }
                )
            }
        }
    }
}
