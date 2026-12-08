package com.org.debrebirhan.eventpulse.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
fun GoogleIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val pBlue = Path().apply {
            moveTo(width * 0.95f, height * 0.51f)
            cubicTo(width * 0.95f, height * 0.45f, width * 0.94f, height * 0.39f, width * 0.92f, height * 0.34f)
            lineTo(width * 0.50f, height * 0.34f)
            lineTo(width * 0.50f, height * 0.53f)
            lineTo(width * 0.76f, height * 0.53f)
            cubicTo(width * 0.75f, height * 0.61f, width * 0.70f, height * 0.68f, width * 0.63f, height * 0.73f)
            lineTo(width * 0.63f, height * 0.88f)
            lineTo(width * 0.84f, height * 0.88f)
            cubicTo(width * 0.96f, height * 0.77f, width * 1.02f, height * 0.59f, width * 0.95f, height * 0.51f)
            close()
        }
        drawPath(pBlue, color = Color(0xFF4285F4))

        val pGreen = Path().apply {
            moveTo(width * 0.50f, height * 0.98f)
            cubicTo(width * 0.63f, height * 0.98f, width * 0.74f, height * 0.93f, width * 0.84f, height * 0.88f)
            lineTo(width * 0.63f, height * 0.73f)
            cubicTo(width * 0.59f, height * 0.75f, width * 0.55f, height * 0.77f, width * 0.50f, height * 0.77f)
            cubicTo(width * 0.36f, height * 0.77f, width * 0.25f, height * 0.68f, width * 0.21f, height * 0.56f)
            lineTo(width * 0.01f, height * 0.56f)
            lineTo(width * 0.01f, height * 0.72f)
            cubicTo(width * 0.11f, height * 0.91f, width * 0.29f, height * 0.98f, width * 0.50f, height * 0.98f)
            close()
        }
        drawPath(pGreen, color = Color(0xFF34A853))

        val pYellow = Path().apply {
            moveTo(width * 0.21f, height * 0.56f)
            cubicTo(width * 0.20f, height * 0.52f, width * 0.19f, height * 0.48f, width * 0.19f, height * 0.44f)
            cubicTo(width * 0.19f, height * 0.40f, width * 0.20f, height * 0.36f, width * 0.21f, height * 0.32f)
            lineTo(width * 0.21f, height * 0.16f)
            lineTo(width * 0.01f, height * 0.16f)
            cubicTo(-0.03f, height * 0.25f, -0.05f, height * 0.34f, -0.05f, height * 0.44f)
            cubicTo(-0.05f, height * 0.54f, -0.03f, height * 0.63f, width * 0.01f, height * 0.72f)
            lineTo(width * 0.21f, height * 0.56f)
            close()
        }
        drawPath(pYellow, color = Color(0xFFFBBC05))

        val pRed = Path().apply {
            moveTo(width * 0.50f, height * 0.21f)
            cubicTo(width * 0.58f, height * 0.21f, width * 0.65f, height * 0.24f, width * 0.70f, height * 0.29f)
            lineTo(width * 0.85f, height * 0.14f)
            cubicTo(width * 0.75f, height * 0.05f, width * 0.63f, 0f, width * 0.50f, 0f)
            cubicTo(width * 0.29f, 0f, width * 0.11f, height * 0.12f, width * 0.01f, height * 0.31f)
            lineTo(width * 0.21f, height * 0.47f)
            cubicTo(width * 0.25f, height * 0.35f, width * 0.36f, height * 0.21f, width * 0.50f, height * 0.21f)
            close()
        }
        drawPath(pRed, color = Color(0xFFEA4335))
    }
}

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToSignUp: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val eventPulseOrange = Color(0xFFD35400)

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
                        onLoginSuccess()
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
        googleSignInClient.signOut().addOnCompleteListener {
            googleSignInLauncher.launch(googleSignInClient.signInIntent)
        }
    }

    LaunchedEffect(email, password) {
        if (errorMessage.isNotEmpty()) errorMessage = ""
        if (emailError != null && isValidEmail(email)) emailError = null
        if (passwordError != null && password.isNotBlank()) passwordError = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Welcome Back",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = eventPulseOrange,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Email Field
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; emailError = null },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            isError = emailError != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = eventPulseOrange,
                focusedLabelColor = eventPulseOrange
            )
        )
        if (emailError != null) {
            Text(
                text = emailError!!,
                color = Color.Red,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Password Field
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; passwordError = null },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            isError = passwordError != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = eventPulseOrange,
                focusedLabelColor = eventPulseOrange
            )
        )
        if (passwordError != null) {
            Text(
                text = passwordError!!,
                color = Color.Red,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, top = 2.dp)
            )
        }

        if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = Color.Red,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (isLoading) {
            CircularProgressIndicator(color = eventPulseOrange)
        } else {
            Button(
                onClick = {
                    var valid = true
                    if (email.isBlank() || !isValidEmail(email)) {
                        emailError = "Please enter a valid email address"
                        valid = false
                    }
                    if (password.isBlank()) {
                        passwordError = "Please enter your password"
                        valid = false
                    }

                    if (valid) {
                        isLoading = true
                        errorMessage = ""

                        viewModel.signIn(email, password) { success, error ->
                            isLoading = false
                            if (success) {
                                onLoginSuccess()
                            } else {
                                errorMessage = error ?: "Incorrect email or password. Please try again."
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = eventPulseOrange)
            ) {
                Text("Login", fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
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

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = onNavigateToSignUp) {
                Text("Don't have an account? Sign Up", color = eventPulseOrange)
            }
        }
    }
}
