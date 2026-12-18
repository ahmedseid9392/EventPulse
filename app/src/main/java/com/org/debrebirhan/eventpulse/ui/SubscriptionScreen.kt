package com.org.debrebirhan.eventpulse.ui

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.org.debrebirhan.eventpulse.data.PaymentRepository
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import java.util.UUID

data class SubPlanOption(
    val id: String,
    val title: String,
    val price: String,
    val durationDays: Int,
    val durationLabel: String,
    val description: String,
    val isPopular: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onSubscriptionSuccess: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val paymentRepository = remember { PaymentRepository() }
    val userData by authViewModel.userData.collectAsState()

    val currentEmail = (userData?.get("email") as? String) ?: authViewModel.currentUserEmail ?: ""
    val currentName = (userData?.get("fullName") as? String) ?: ""
    val currentPhone = (userData?.get("phoneNumber") as? String) ?: (userData?.get("orgPhone") as? String) ?: ""

    val isSubscribed = userData?.get("isSubscribed") as? Boolean ?: false
    val activePlanName = userData?.get("subscriptionPlan") as? String ?: "Free"
    val expiryDateMs = (userData?.get("subscriptionExpiryDate") as? Long)
        ?: (userData?.get("subscriptionExpiryDate") as? Double)?.toLong() ?: 0L

    val remainingDays = if (isSubscribed && expiryDateMs > System.currentTimeMillis()) {
        ((expiryDateMs - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)).coerceAtLeast(1)
    } else 0

    // Dynamic rates loaded from Firestore with fallbacks
    var monthlyRate by remember { mutableStateOf("500") }
    var sixMonthRate by remember { mutableStateOf("2000") }
    var oneYearRate by remember { mutableStateOf("4500") }

    LaunchedEffect(Unit) {
        FirebaseFirestore.getInstance()
            .collection("settings")
            .document("subscription_plans")
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    doc.getDouble("monthly")?.let { monthlyRate = it.toInt().toString() }
                    doc.getDouble("sixMonth")?.let { sixMonthRate = it.toInt().toString() }
                    doc.getDouble("oneYear")?.let { oneYearRate = it.toInt().toString() }
                }
            }
    }

    val planOptions = listOf(
        SubPlanOption(
            id = "monthly",
            title = "Monthly Plan",
            price = monthlyRate,
            durationDays = 30,
            durationLabel = "30 Days",
            description = "Flexible monthly subscription for active organizers",
            isPopular = false
        ),
        SubPlanOption(
            id = "six_month",
            title = "6-Month Pass",
            price = sixMonthRate,
            durationDays = 180,
            durationLabel = "180 Days",
            description = "Best value for recurring events with ~33% savings",
            isPopular = true
        ),
        SubPlanOption(
            id = "one_year",
            title = "1-Year Pass",
            price = oneYearRate,
            durationDays = 365,
            durationLabel = "365 Days",
            description = "Full annual unlimited event publishing pass",
            isPopular = false
        )
    )

    var selectedPlan by remember { mutableStateOf(planOptions[1]) }

    var name by remember { mutableStateOf(currentName) }
    var email by remember { mutableStateOf(currentEmail) }
    var phone by remember { mutableStateOf(currentPhone) }

    var currentTxRef by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun launchChapaCheckoutUrl(url: String) {
        try {
            val customTabsIntent = CustomTabsIntent.Builder().build()
            customTabsIntent.launchUrl(context, Uri.parse(url))
        } catch (e: Exception) {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(browserIntent)
        }
    }

    fun verifyAndActivateSubscription(txRef: String) {
        isVerifying = true
        errorMessage = null

        coroutineScope.launch {
            val verifyResult = paymentRepository.verifyPayment(txRef)
            verifyResult.fold(
                onSuccess = {
                    authViewModel.activateOrganizerSubscription(
                        planKey = selectedPlan.id,
                        durationDays = selectedPlan.durationDays
                    ) { success, err ->
                        isVerifying = false
                        if (success) {
                            showCheckoutDialog = false
                            showSuccessDialog = true
                        } else {
                            errorMessage = err ?: "Failed to update subscription status."
                        }
                    }
                },
                onFailure = { error ->
                    isVerifying = false
                    errorMessage = error.message ?: "Chapa payment verification failed. Subscription not activated."
                }
            )
        }
    }

    fun startChapaSubscriptionCheckout() {
        if (name.isBlank() || email.isBlank() || phone.isBlank()) {
            errorMessage = "Please fill in all billing details."
            return
        }

        isProcessing = true
        errorMessage = null

        val nameParts = name.trim().split(" ")
        val firstName = nameParts.firstOrNull() ?: "Organizer"
        val lastName = if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else "User"

        val txRef = "EP-SUB-${authViewModel.currentUserId ?: "org"}-${UUID.randomUUID().toString().take(8)}"
        currentTxRef = txRef

        coroutineScope.launch {
            val result = paymentRepository.initializePayment(
                amount = selectedPlan.price,
                email = email,
                firstName = firstName,
                lastName = lastName,
                phoneNumber = phone,
                txRef = txRef,
                title = "Organizer ${selectedPlan.title}",
                description = "Organizer ${selectedPlan.title} (${selectedPlan.price} ETB)"
            )

            isProcessing = false
            result.fold(
                onSuccess = { checkoutUrl ->
                    showCheckoutDialog = true
                    launchChapaCheckoutUrl(checkoutUrl)
                },
                onFailure = { error ->
                    errorMessage = error.message ?: "Failed to initialize Chapa subscription payment."
                }
            )
        }
    }

    if (showCheckoutDialog && currentTxRef != null) {
        ConfirmDialog(
            title = "Chapa Checkout",
            message = "Complete the ${selectedPlan.price} ETB subscription payment in the browser, then tap 'Verify Payment' below." + if (!errorMessage.isNullOrEmpty()) "\n\n$errorMessage" else "",
            confirmText = "Verify Payment",
            cancelText = "Cancel",
            onConfirm = { currentTxRef?.let { verifyAndActivateSubscription(it) } },
            onDismiss = {
                showCheckoutDialog = false
                errorMessage = null
            }
        )
    }

    if (showSuccessDialog) {
        ConfirmDialog(
            title = "Subscription Activated! 🎉",
            message = "Your ${selectedPlan.price} ETB payment for ${selectedPlan.title} was verified successfully. You now have unlimited event posting!",
            confirmText = "Go to Dashboard",
            cancelText = null,
            onConfirm = {
                showSuccessDialog = false
                onSubscriptionSuccess()
            },
            onDismiss = { }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Organizer Subscriptions",
                onBackClick = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Active status badge card if subscribed
            if (isSubscribed) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Active Subscription: ${activePlanName.uppercase()}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Remaining Time: $remainingDays day(s) left. When your subscription finishes, your plan will return to Free (3 events max).",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            Text(
                text = "Choose Subscription Plan",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 3 Subscription Plan Options
            planOptions.forEach { plan ->
                val isSelected = selectedPlan.id == plan.id
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedPlan = plan }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                if (plan.isPopular) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "POPULAR",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = "${plan.price} ETB (${plan.durationLabel})",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = plan.description,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            Text(
                text = "Billing Details",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier.fillMaxWidth()
            )

            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "Full Name",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            AppTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email Address",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )

            AppTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone Number",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                )
            )

            if (!errorMessage.isNullOrEmpty()) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.error
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            PrimaryButton(
                text = "Pay ${selectedPlan.price} ETB with Chapa",
                onClick = { startChapaSubscriptionCheckout() },
                isLoading = isProcessing,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
