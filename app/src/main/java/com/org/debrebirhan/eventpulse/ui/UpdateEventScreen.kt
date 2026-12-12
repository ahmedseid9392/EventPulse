package com.org.debrebirhan.eventpulse.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.ui.components.EventMapPickerDialog
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateEventScreen(
    event: Event,
    eventViewModel: EventViewModel,
    onBack: () -> Unit,
    onSuccess: () -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(event.title) }
    var location by remember { mutableStateOf(event.location) }
    var date by remember { mutableStateOf(event.date) }
    var latitude by remember { mutableStateOf(event.latitude) }
    var longitude by remember { mutableStateOf(event.longitude) }

    var showMapPicker by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    if (showMapPicker) {
        EventMapPickerDialog(
            initialLatitude = latitude,
            initialLongitude = longitude,
            onLocationSelected = { lat, lng ->
                latitude = lat
                longitude = lng
            },
            onDismiss = { showMapPicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.update_event), color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.event_title), color = Color.Gray) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location Address", color = Color.Gray) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )

            OutlinedButton(
                onClick = { showMapPicker = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (latitude != null && longitude != null)
                        "Coordinates Set: ${String.format(Locale.getDefault(), "%.4f, %.4f", latitude, longitude)}"
                    else
                        "Select Venue Pin on Map"
                )
            }

            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.date), color = Color.Gray) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )

            Button(
                onClick = {
                    isLoading = true
                    val updatedEvent = event.copy(
                        title = title,
                        location = location,
                        date = date,
                        latitude = latitude,
                        longitude = longitude
                    )
                    eventViewModel.updateEvent(
                        updatedEvent,
                        onSuccess = {
                            isLoading = false
                            Toast.makeText(context, "Event updated successfully!", Toast.LENGTH_SHORT).show()
                            onSuccess()
                        },
                        onError = { err ->
                            isLoading = false
                            Toast.makeText(context, "Failed to update: $err", Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                } else {
                    Text(androidx.compose.ui.res.stringResource(com.org.debrebirhan.eventpulse.R.string.save_changes), color = Color.White)
                }
            }
        }
    }
}
