package com.org.debrebirhan.eventpulse.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.navigation.BottomNavItem
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.ui.theme.IvoryLight
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizerWaitingScreen(
    navController: NavController,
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
    val profileImageUrl = userData?.get("profileImageUrl")?.toString() ?: userData?.get("photoUrl")?.toString()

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
            AppTopBar(
                title = stringResource(R.string.organizer_verification),
                profileImageUrl = profileImageUrl,
                onProfileClick = { navController.navigate(BottomNavItem.Profile.route) },
                onNotificationClick = {
                    Toast.makeText(context, "Notifications active", Toast.LENGTH_SHORT).show()
                },
                actions = {
                    IconButton(
                        onClick = { authViewModel.fetchUserProfile() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = IvoryLight)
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
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(90.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.HourglassEmpty,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Text(
                text = if (approvalStatus == "rejected") "Application Rejected" else "Approval Pending",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (approvalStatus == "rejected") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
                )
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (approvalStatus == "rejected")
                            "Your organizer request was rejected by Admin. Please submit valid verification documents and explanation text below to resubmit."
                        else
                            "Your account requires Admin approval before accessing the Organizer Dashboard. Please submit your verification details below.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Submit Verification Info to Admin",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Document Upload Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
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
                        Text(
                            text = stringResource(R.string.tap_upload_id),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Text(
                            text = stringResource(R.string.supported_images),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            AppTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = stringResource(R.string.details_admin_hint),
                placeholder = stringResource(R.string.details_admin_placeholder),
                singleLine = false,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (!message.isNullOrEmpty()) {
                Text(
                    text = message!!,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (message!!.contains("successfully")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            PrimaryButton(
                text = stringResource(R.string.send_details_admin),
                isLoading = isLoading,
                onClick = {
                    if (selectedImageUri == null && existingDocUrl.isBlank()) {
                        message = "Please select a verification document/file to upload."
                        return@PrimaryButton
                    }
                    if (notesText.isBlank()) {
                        message = "Please enter explanation text for Admin."
                        return@PrimaryButton
                    }

                    isLoading = true
                    message = null

                    val submitData: (String) -> Unit = { docUrl ->
                        authViewModel.submitOrganizerApproval(docUrl, notesText) { success, err ->
                            isLoading = false
                            if (success) {
                                message = "Verification submitted successfully! Please wait for Admin approval."
                                Toast.makeText(context, context.getString(R.string.details_sent_admin), Toast.LENGTH_SHORT).show()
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
                modifier = Modifier.fillMaxWidth()
            )

            SecondaryButton(
                text = stringResource(R.string.check_approval_status),
                onClick = { authViewModel.fetchUserProfile() },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
