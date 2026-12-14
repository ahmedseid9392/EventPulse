package com.org.debrebirhan.eventpulse.ui

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import com.org.debrebirhan.eventpulse.data.PaymentRepository
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import java.util.UUID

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
                    authViewModel.activateOrganizerSubscription { success, err ->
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
                amount = "500",
                email = email,
                firstName = firstName,
                lastName = lastName,
                phoneNumber = phone,
                txRef = txRef,
                title = "Organizer Pro Subscription",
                description = "Monthly 500 ETB Organizer Pro Plan"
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
            title = "Chapa Sandbox Checkout",
            message = "Complete the 500 ETB subscription payment in the browser, then tap 'Verify Payment' below." + if (!errorMessage.isNullOrEmpty()) "\n\n$errorMessage" else "",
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
            title = "Chapa Payment Verified!",
            message = "Your 500 ETB subscription payment was verified successfully. You are now an Organizer Pro member!",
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
                title = "Organizer Subscription",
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
            // Subscription Plan Hero Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Organizer Pro Plan",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "POPULAR",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "500 ETB / month",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val features = listOf(
                        "Post Unlimited Events (Free limit is 3 events)",
                        "Priority Event Approvals",
                        "Detailed Analytics & Ticket Management",
                        "24/7 Organizer Support"
                    )

                    features.forEach { feature ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = feature,
                                style = MaterialTheme.typography.bodyMedium.copy(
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
                text = "Pay 500 ETB with Chapa",
                onClick = { startChapaSubscriptionCheckout() },
                isLoading = isProcessing,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
