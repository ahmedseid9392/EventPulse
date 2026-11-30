package com.org.debrebirhan.eventpulse.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel

@Composable
fun SignUpScreen(viewModel: AuthViewModel, onNavigateBack: () -> Unit) {

    var fullName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("+251") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Role Selection
    var selectedRole by remember { mutableStateOf("Attendee") }

    // Organizer Fields
    var orgName by remember { mutableStateOf("") }
    var orgPhone by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val context = LocalContext.current
    val eventPulseOrange = Color(0xFFD35400)
    val scrollState = rememberScrollState()

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                isLoading = true
                errorMessage = ""
                viewModel.signInWithGoogle(idToken) { success, error ->
                    isLoading = false
                    if (success) {
                        onNavigateBack()
                    } else {
                        errorMessage = error ?: "Google Sign-In failed"
                    }
                }
            } else {
                errorMessage = "Could not retrieve Google ID Token"
            }
        } catch (e: ApiException) {
            if (e.statusCode != 12501) {
                errorMessage = "Google Sign-In failed (${e.statusCode}): ${e.localizedMessage}"
            }
        }
    }

    fun launchGoogleSignIn() {
        val webClientId = try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else "790739257404-placeholder.apps.googleusercontent.com"
        } catch (e: Exception) {
            "790739257404-placeholder.apps.googleusercontent.com"
        }

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .requestProfile()
            .build()

        val googleSignInClient = GoogleSignIn.getClient(context, gso)
        googleSignInLauncher.launch(googleSignInClient.signInIntent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Create Your Account",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = eventPulseOrange,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Full Name Field
        TextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth(),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFFDF2E9),
                unfocusedContainerColor = Color(0xFFF2F2F2),
                focusedIndicatorColor = eventPulseOrange,
                focusedLabelColor = eventPulseOrange
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Phone Number Field
        TextField(
            value = phoneNumber,
            onValueChange = { phoneNumber = it },
            label = { Text("Phone Number") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFFDF2E9),
                unfocusedContainerColor = Color(0xFFF2F2F2),
                focusedIndicatorColor = eventPulseOrange,
                focusedLabelColor = eventPulseOrange
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Email Field
        TextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFFDF2E9),
                unfocusedContainerColor = Color(0xFFF2F2F2),
                focusedIndicatorColor = eventPulseOrange,
                focusedLabelColor = eventPulseOrange
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Role Selection
        Text(
            text = "Register as:",
            modifier = Modifier.align(Alignment.Start),
            fontWeight = FontWeight.Medium,
            color = Color.Gray
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            RadioButton(
                selected = selectedRole == "Attendee",
                onClick = { selectedRole = "Attendee" },
                colors = RadioButtonDefaults.colors(
                    selectedColor = eventPulseOrange
                )
            )

            Text("Attendee")

            Spacer(modifier = Modifier.width(16.dp))

            RadioButton(
                selected = selectedRole == "Organizer",
                onClick = { selectedRole = "Organizer" },
                colors = RadioButtonDefaults.colors(
                    selectedColor = eventPulseOrange
                )
            )

            Text("Organizer")
        }

        // Organizer Fields
        if (selectedRole == "Organizer") {

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = orgName,
                onValueChange = { orgName = it },
                label = { Text("Organization Name") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFFDF2E9),
                    unfocusedContainerColor = Color(0xFFF2F2F2),
                    focusedIndicatorColor = eventPulseOrange
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = orgPhone,
                onValueChange = { orgPhone = it },
                label = { Text("Organization Phone") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFFDF2E9),
                    unfocusedContainerColor = Color(0xFFF2F2F2),
                    focusedIndicatorColor = eventPulseOrange
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Password Field
        TextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFFDF2E9),
                unfocusedContainerColor = Color(0xFFF2F2F2),
                focusedIndicatorColor = eventPulseOrange
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Confirm Password Field
        TextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFFDF2E9),
                unfocusedContainerColor = Color(0xFFF2F2F2),
                focusedIndicatorColor = eventPulseOrange
            )
        )

        // Error Message
        if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = Color.Red,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        if (isLoading) {

            CircularProgressIndicator(
                color = eventPulseOrange
            )

        } else {

            Button(
                onClick = {

                    when {

                        fullName.isEmpty() ||
                                email.isEmpty() ||
                                password.isEmpty() ||
                                confirmPassword.isEmpty() -> {

                            errorMessage = "Please fill all required fields"
                        }

                        password.length < 6 -> {

                            errorMessage =
                                "Password must be at least 6 characters"
                        }

                        password != confirmPassword -> {

                            errorMessage =
                                "Passwords do not match!"
                        }

                        selectedRole == "Organizer" &&
                                (orgName.isEmpty() || orgPhone.isEmpty()) -> {

                            errorMessage =
                                "Please fill Organization details"
                        }

                        else -> {

                            errorMessage = ""
                            isLoading = true

                            viewModel.signUp(
                                fullName,
                                phoneNumber,
                                email,
                                password,
                                selectedRole,
                                orgName,
                                orgPhone
                            ) { success, error ->

                                isLoading = false

                                if (success) {
                                    onNavigateBack()
                                } else {
                                    errorMessage =
                                        error ?: "Registration Failed"
                                }
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = eventPulseOrange
                )
            ) {

                Text(
                    text = "Register",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray)
                Text(
                    text = "  OR  ",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Google Sign-In Button (Attendee only)
            OutlinedButton(
                onClick = { launchGoogleSignIn() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFFAFAFA))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    GoogleIcon(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Continue with Google (Attendee)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF333333)
                    )
                }
            }

            TextButton(
                onClick = onNavigateBack,
                modifier = Modifier.padding(top = 8.dp)
            ) {

                Text(
                    "Already have an account? Login",
                    color = eventPulseOrange
                )
            }
        }
    }
}