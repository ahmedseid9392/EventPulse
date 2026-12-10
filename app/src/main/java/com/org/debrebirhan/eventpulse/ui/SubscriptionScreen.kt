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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.org.debrebirhan.eventpulse.data.PaymentRepository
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
    val accentOrange = Color(0xFFD35400)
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
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Chapa Sandbox Checkout", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Complete the 500 ETB subscription payment in the browser, then tap 'Verify Payment' below.")
                    if (!errorMessage.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { currentTxRef?.let { verifyAndActivateSubscription(it) } },
                    enabled = !isVerifying,
                    colors = ButtonDefaults.buttonColors(containerColor = accentOrange)
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verifying...")
                    } else {
                        Text("Verify Payment", color = Color.White)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showCheckoutDialog = false
                        errorMessage = null
                    },
                    enabled = !isVerifying
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(48.dp)) },
            title = { Text("Chapa Payment Verified!", fontWeight = FontWeight.Bold) },
            text = { Text("Your 500 ETB subscription payment was verified successfully. You are now an Organizer Pro member!") },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onSubscriptionSuccess()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentOrange)
                ) {
                    Text("Go to Dashboard", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Organizer Subscription", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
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
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF1C40F))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Organizer Pro Plan", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            color = accentOrange,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "POPULAR",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "500 ETB / month",
                        color = accentOrange,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val features = listOf(
                        "Post Unlimited Events (Free limit is 3 events)",
                        "Priority Event Approvals",
                        "Detailed Analytics & Ticket Management",
                        "24/7 Organizer Support"
                    )

                    features.forEach { feature ->
                        Row(modifier = Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2ECC71), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(feature, color = Color.LightGray, fontSize = 13.sp)
                        }
                    }
                }
            }

            Text(
                text = "Pay via Chapa Sandbox",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            // Billing details fields
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = accentOrange,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Payment Gateway: Chapa",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.DarkGray
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Supports Telebirr, CBE Birr, Bank Cards & MPesa",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrEmpty()) {
                Text(errorMessage!!, color = Color.Red, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { startChapaSubscriptionCheckout() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentOrange),
                enabled = !isProcessing
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Initializing Chapa...", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text("Pay 500 ETB with Chapa", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
