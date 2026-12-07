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
fun SignUpScreen(
    viewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    onSignUpSuccess: () -> Unit = onNavigateBack
) {
    var selectedRole by remember { mutableStateOf("Attendee") } // "Attendee" or "Organizer"

    // Attendee Fields
    var fullName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("+251") }

    // Organizer Fields (Personal Name & Phone removed for Organizer as requested)
    var orgName by remember { mutableStateOf("") }
    var orgPhone by remember { mutableStateOf("+251") }

    // Shared Fields
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Field Errors
    var fullNameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var orgNameError by remember { mutableStateOf<String?>(null) }
    var orgPhoneError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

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
                        onSignUpSuccess()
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
            .background(MaterialTheme.colorScheme.background)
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
            modifier = Modifier.padding(bottom = 20.dp)
        )

        // Standard Material 3 Role Selector (Segmented Tabs)
        Text(
            text = "Select Registration Role",
            modifier = Modifier
                .align(Alignment.Start)
                .padding(bottom = 8.dp),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.DarkGray
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(Color(0xFFF2F4F4), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val isAttendee = selectedRole == "Attendee"

            Button(
                onClick = { selectedRole = "Attendee" },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAttendee) eventPulseOrange else Color.Transparent,
                    contentColor = if (isAttendee) Color.White else Color.DarkGray
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text("Attendee", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Button(
                onClick = { selectedRole = "Organizer" },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!isAttendee) eventPulseOrange else Color.Transparent,
                    contentColor = if (!isAttendee) Color.White else Color.DarkGray
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text("Organizer", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Dynamic Fields based on Selected Role (Attendee vs Organizer)
        if (selectedRole == "Attendee") {
            // Attendee Fields: Full Name & Phone Number
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; fullNameError = null },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = fullNameError != null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = eventPulseOrange,
                    focusedLabelColor = eventPulseOrange
                )
            )
            if (fullNameError != null) {
                Text(text = fullNameError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it; phoneError = null },
                label = { Text("Phone Number (e.g. +2519... or 09...)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = phoneError != null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = eventPulseOrange,
                    focusedLabelColor = eventPulseOrange
                )
            )
            if (phoneError != null) {
                Text(text = phoneError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp))
            }
        } else {
            // Organizer Fields: Organization Name & Organization Phone ONLY (Personal Full Name & Phone removed)
            OutlinedTextField(
                value = orgName,
                onValueChange = { orgName = it; orgNameError = null },
                label = { Text("Organization Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = orgNameError != null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = eventPulseOrange,
                    focusedLabelColor = eventPulseOrange
                )
            )
            if (orgNameError != null) {
                Text(text = orgNameError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = orgPhone,
                onValueChange = { orgPhone = it; orgPhoneError = null },
                label = { Text("Organization Phone (e.g. +2519... or 09...)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = orgPhoneError != null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = eventPulseOrange,
                    focusedLabelColor = eventPulseOrange
                )
            )
            if (orgPhoneError != null) {
                Text(text = orgPhoneError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Email Field (Shared)
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; emailError = null },
            label = { Text("Email Address") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = emailError != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = eventPulseOrange,
                focusedLabelColor = eventPulseOrange
            )
        )
        if (emailError != null) {
            Text(text = emailError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Password Field (Shared)
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; passwordError = null },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = passwordError != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = eventPulseOrange,
                focusedLabelColor = eventPulseOrange
            )
        )
        PasswordStrengthIndicator(password = password)
        if (passwordError != null) {
            Text(text = passwordError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Confirm Password Field (Shared)
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; confirmPasswordError = null },
            label = { Text("Confirm Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = confirmPasswordError != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = eventPulseOrange,
                focusedLabelColor = eventPulseOrange
            )
        )
        if (confirmPasswordError != null) {
            Text(text = confirmPasswordError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp))
        }

        // General Error Message
        if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = Color.Red,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (isLoading) {
            CircularProgressIndicator(color = eventPulseOrange)
        } else {
            Button(
                onClick = {
                    var valid = true

                    val finalFullName: String
                    val finalPhone: String

                    if (selectedRole == "Attendee") {
                        if (fullName.isBlank() || fullName.length < 3) {
                            fullNameError = "Please enter a valid full name (at least 3 characters)"
                            valid = false
                        }
                        if (phoneNumber.isBlank() || !isValidEthiopianPhone(phoneNumber)) {
                            phoneError = "Enter a valid Ethiopian phone (+2519..., +2517..., 09..., or 07...)"
                            valid = false
                        }
                        finalFullName = fullName
                        finalPhone = phoneNumber
                    } else {
                        if (orgName.isBlank() || orgName.length < 2) {
                            orgNameError = "Organization name is required"
                            valid = false
                        }
                        if (orgPhone.isBlank() || !isValidEthiopianPhone(orgPhone)) {
                            orgPhoneError = "Enter a valid Ethiopian organization phone"
                            valid = false
                        }
                        finalFullName = orgName
                        finalPhone = orgPhone
                    }

                    if (email.isBlank() || !isValidEmail(email)) {
                        emailError = "Please enter a valid email address"
                        valid = false
                    }
                    if (password.isBlank() || password.length < 6) {
                        passwordError = "Password must be at least 6 characters"
                        valid = false
                    }
                    if (confirmPassword != password) {
                        confirmPasswordError = "Passwords do not match"
                        valid = false
                    }

                    if (valid) {
                        errorMessage = ""
                        isLoading = true

                        viewModel.signUp(
                            fullName = finalFullName,
                            phoneNumber = finalPhone,
                            email = email,
                            password = password,
                            role = selectedRole,
                            orgName = if (selectedRole == "Organizer") orgName else null,
                            orgPhone = if (selectedRole == "Organizer") orgPhone else null
                        ) { success, error ->
                            isLoading = false
                            if (success) {
                                onSignUpSuccess()
                            } else {
                                errorMessage = error ?: "Registration Failed"
                            }
                        }
                    } else {
                        errorMessage = "Please fix the validation errors above."
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = eventPulseOrange)
            ) {
                Text(
                    text = "Register as $selectedRole",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            if (selectedRole == "Attendee") {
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    GoogleIcon(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Continue with Google",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    }
                }
            }

            TextButton(
                onClick = onNavigateBack,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text("Already have an account? Login", color = eventPulseOrange)
            }
        }
    }
}
