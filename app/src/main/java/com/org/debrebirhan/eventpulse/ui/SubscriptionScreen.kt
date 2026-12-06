package com.org.debrebirhan.eventpulse.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onSubscriptionSuccess: () -> Unit
) {
    val accentOrange = Color(0xFFD35400)
    val userData by authViewModel.userData.collectAsState()

    val currentEmail = (userData?.get("email") as? String) ?: authViewModel.currentUserEmail ?: ""
    val currentName = (userData?.get("fullName") as? String) ?: ""
    val currentPhone = (userData?.get("phoneNumber") as? String) ?: (userData?.get("orgPhone") as? String) ?: ""

    var name by remember { mutableStateOf(currentName) }
    var email by remember { mutableStateOf(currentEmail) }
    var phone by remember { mutableStateOf(currentPhone) }
    var selectedPaymentMethod by remember { mutableStateOf("Telebirr via Chapa") }

    var isProcessing by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(48.dp)) },
            title = { Text("Chapa Payment Successful!", fontWeight = FontWeight.Bold) },
            text = { Text("Your 500 ETB subscription has been processed successfully. You can now post unlimited events on EventPulse!") },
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
                text = "Pay via Chapa (Mock Payment)",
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

            Text(
                text = "Select Chapa Payment Channel",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth()
            )

            val chapaOptions = listOf("Telebirr via Chapa", "CBE Birr via Chapa", "Bank Card / BOA via Chapa")
            chapaOptions.forEach { method ->
                Surface(
                    onClick = { selectedPaymentMethod = method },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedPaymentMethod == method) Color(0xFFFFF3E0) else Color.Transparent,
                    border = BorderStroke(1.dp, if (selectedPaymentMethod == method) accentOrange else Color.LightGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPaymentMethod == method,
                            onClick = { selectedPaymentMethod = method },
                            colors = RadioButtonDefaults.colors(selectedColor = accentOrange)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(method, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    }
                }
            }

            if (!errorMessage.isNullOrEmpty()) {
                Text(errorMessage!!, color = Color.Red, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (name.isBlank() || email.isBlank() || phone.isBlank()) {
                        errorMessage = "Please fill in all billing details."
                        return@Button
                    }
                    errorMessage = null
                    isProcessing = true

                    authViewModel.activateOrganizerSubscription { success, err ->
                        isProcessing = false
                        if (success) {
                            showSuccessDialog = true
                        } else {
                            errorMessage = err ?: "Failed to process payment."
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentOrange),
                enabled = !isProcessing
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Pay 500 ETB with Chapa", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
