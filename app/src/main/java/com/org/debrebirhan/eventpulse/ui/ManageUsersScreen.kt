package com.org.debrebirhan.eventpulse.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.org.debrebirhan.eventpulse.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageUsersScreen(
    adminViewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val users by adminViewModel.users.collectAsState()
    var userToDelete by remember { mutableStateOf<Pair<String, String>?>(null) } // UID and Name
    var selectedTab by remember { mutableStateOf(0) } // 0: All Users, 1: Pending Organizers

    LaunchedEffect(Unit) {
        adminViewModel.fetchAllUsers()
    }

    if (userToDelete != null) {
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            title = { Text("Confirm Delete") },
            text = { Text("Are you sure you want to delete ${userToDelete?.second}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        userToDelete?.let { pair ->
                            adminViewModel.deleteUser(pair.first) {
                                userToDelete = null
                                Toast.makeText(context, "User deleted", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) { Text("Delete", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) { Text("Cancel") }
            }
        )
    }

    val pendingOrganizers = users.filter {
        it["role"]?.toString() == "Organizer" && it["isApproved"] as? Boolean != true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Users & Organizers", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("All Users (${users.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Pending Organizers (${pendingOrganizers.size})") }
                )
            }

            val listToDisplay = if (selectedTab == 1) pendingOrganizers else users

            if (listToDisplay.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (selectedTab == 1) "No pending organizer requests" else "No users found",
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(listToDisplay) { user ->
                        val uid = user["uid"]?.toString().orEmpty()
                        val name = user["fullName"]?.toString() ?: "Unknown User"
                        val email = user["email"]?.toString() ?: "No Email"
                        val role = user["role"]?.toString() ?: "Attendee"
                        val isApproved = user["isApproved"] as? Boolean ?: false
                        val approvalStatus = user["approvalStatus"]?.toString() ?: "pending"
                        val approvalDocUrl = user["approvalDocumentUrl"]?.toString() ?: ""
                        val approvalNotes = user["approvalNotes"]?.toString() ?: ""
                        val orgName = user["orgName"]?.toString() ?: ""
                        val orgPhone = user["orgPhone"]?.toString() ?: ""

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (role == "Organizer" && !isApproved) Color(0xFFFFF8E1) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text(email, fontSize = 13.sp, color = Color.Gray)
                                    }

                                    Surface(
                                        color = when {
                                            role == "admin" -> Color.Red.copy(alpha = 0.15f)
                                            role == "Organizer" && isApproved -> Color(0xFF2E7D32).copy(alpha = 0.15f)
                                            role == "Organizer" -> Color(0xFFD35400).copy(alpha = 0.15f)
                                            else -> Color.Blue.copy(alpha = 0.1f)
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (role == "Organizer") {
                                                if (isApproved) "Approved Organizer" else "Pending Organizer"
                                            } else role,
                                            color = when {
                                                role == "admin" -> Color.Red
                                                role == "Organizer" && isApproved -> Color(0xFF2E7D32)
                                                role == "Organizer" -> Color(0xFFD35400)
                                                else -> Color.Blue
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }

                                    IconButton(onClick = { userToDelete = uid to name }) {
                                        Icon(Icons.Default.Delete, tint = Color.Red, contentDescription = "Delete User")
                                    }
                                }

                                if (role == "Organizer") {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (orgName.isNotBlank()) Text("Org Name: $orgName", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    if (orgPhone.isNotBlank()) Text("Org Phone: $orgPhone", fontSize = 13.sp, color = Color.DarkGray)

                                    if (approvalNotes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Submitted Notes: \"$approvalNotes\"", fontSize = 13.sp, color = Color(0xFF424242), fontWeight = FontWeight.Medium)
                                    }

                                    if (approvalDocUrl.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Submitted Verification Document:", fontSize = 12.sp, color = Color.Gray)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Card(
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(140.dp)
                                        ) {
                                            AsyncImage(
                                                model = approvalDocUrl,
                                                contentDescription = "Verification File",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }

                                    if (!isApproved) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    adminViewModel.approveOrganizer(uid) {
                                                        Toast.makeText(context, "$name Approved as Organizer!", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Approve", fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    adminViewModel.rejectOrganizer(uid) {
                                                        Toast.makeText(context, "$name Request Rejected", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                                border = BorderStroke(1.dp, Color.Red),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Reject", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
