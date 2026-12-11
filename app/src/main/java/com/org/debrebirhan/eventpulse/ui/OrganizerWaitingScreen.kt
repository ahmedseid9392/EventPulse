package com.org.debrebirhan.eventpulse.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizerWaitingScreen(
    authViewModel: AuthViewModel,
    onApproved: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val userData by authViewModel.userData.collectAsState()

    val isApproved = userData?.get("isApproved") as? Boolean ?: false
    val approvalStatus = userData?.get("approvalStatus") as? String ?: "pending"
    val existingDocUrl = userData?.get("approvalDocumentUrl") as? String ?: ""
    val existingNotes = userData?.get("approvalNotes") as? String ?: ""

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var notesText by remember { mutableStateOf(existingNotes) }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(userData) {
        if (userData == null) {
            authViewModel.fetchUserProfile()
        } else if (isApproved) {
            onApproved()
        }
    }

    LaunchedEffect(existingNotes) {
        if (notesText.isBlank() && existingNotes.isNotBlank()) {
            notesText = existingNotes
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.organizer_verification), fontWeight = FontWeight.Bold, color = Color.White) },
                actions = {
                    IconButton(onClick = { authViewModel.fetchUserProfile() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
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
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (approvalStatus == "rejected") Color.Red.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                modifier = Modifier.size(90.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.HourglassEmpty,
                        contentDescription = null,
                        tint = if (approvalStatus == "rejected") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Text(
                text = if (approvalStatus == "rejected") "Application Rejected" else "Approval Pending",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (approvalStatus == "rejected") Color.Red else Color.Black
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (approvalStatus == "rejected") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = if (approvalStatus == "rejected") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (approvalStatus == "rejected")
                            "Your organizer request was rejected by Admin. Please submit valid verification documents and explanation text below to resubmit."
                        else
                            "Your account requires Admin approval before accessing the Organizer Dashboard. Please submit your verification details below.",
                        fontSize = 14.sp,
                        color = Color.DarkGray
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Submit Verification Info to Admin",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            // Document Upload Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.Gray, RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { filePickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (selectedImageUri != null || existingDocUrl.isNotBlank()) {
                    AsyncImage(
                        model = selectedImageUri ?: existingDocUrl,
                        contentDescription = "Uploaded Document",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.tap_upload_id), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.supported_images), color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }

            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.details_admin_hint)) },
                placeholder = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.details_admin_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                shape = RoundedCornerShape(12.dp)
            )

            if (!message.isNullOrEmpty()) {
                Text(
                    text = message!!,
                    color = if (message!!.contains("successfully")) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = {
                    if (selectedImageUri == null && existingDocUrl.isBlank()) {
                        message = "Please select a verification document/file to upload."
                        return@Button
                    }
                    if (notesText.isBlank()) {
                        message = "Please enter explanation text for Admin."
                        return@Button
                    }

                    isLoading = true
                    message = null

                    val submitData: (String) -> Unit = { docUrl ->
                        authViewModel.submitOrganizerApproval(docUrl, notesText) { success, err ->
                            isLoading = false
                            if (success) {
                                message = "Verification submitted successfully! Please wait for Admin approval."
                                Toast.makeText(context, context.getString(com.org.debrebirhan.eventpulse.R.string.details_sent_admin), Toast.LENGTH_SHORT).show()
                            } else {
                                message = err ?: "Failed to submit details."
                            }
                        }
                    }

                    if (selectedImageUri != null) {
                        authViewModel.uploadImage(context, selectedImageUri!!) { url ->
                            if (url != null) {
                                submitData(url)
                            } else {
                                isLoading = false
                                message = "File upload failed. Please try again."
                            }
                        }
                    } else {
                        submitData(existingDocUrl)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.send_details_admin), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { authViewModel.fetchUserProfile() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.check_approval_status))
            }
        }
    }
}
