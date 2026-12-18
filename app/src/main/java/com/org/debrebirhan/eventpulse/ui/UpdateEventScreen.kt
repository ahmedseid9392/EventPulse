package com.org.debrebirhan.eventpulse.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.ui.components.*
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
            AppTopBar(
                title = stringResource(R.string.update_event),
                onBackClick = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppTextField(
                value = title,
                onValueChange = { title = it },
                label = stringResource(R.string.event_title)
            )

            AppTextField(
                value = location,
                onValueChange = { location = it },
                label = stringResource(R.string.location)
            )

            SecondaryButton(
                text = if (latitude != null && longitude != null)
                    "Coordinates Set: ${String.format(Locale.getDefault(), "%.4f, %.4f", latitude, longitude)}"
                else
                    "Select Venue Pin on Map",
                icon = Icons.Default.Map,
                onClick = { showMapPicker = true },
                modifier = Modifier.fillMaxWidth()
            )

            AppTextField(
                value = date,
                onValueChange = { date = it },
                label = stringResource(R.string.date)
            )

            Spacer(modifier = Modifier.weight(1f))

            PrimaryButton(
                text = stringResource(R.string.save_changes),
                isLoading = isLoading,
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
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
