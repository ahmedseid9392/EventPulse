package com.org.debrebirhan.eventpulse.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventScreen(
    authViewModel: AuthViewModel,
    eventViewModel: EventViewModel,
    organizerId: String,
    eventId: String? = null,
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    onRequireSubscription: () -> Unit = {}
) {
    val context = LocalContext.current

    val currentOrgId = organizerId.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
    val userData by authViewModel.userData.collectAsState()
    val isSubscribed = userData?.get("isSubscribed") as? Boolean ?: false
    val createdEventsCount = remember(eventViewModel.organizerEvents.value) {
        eventViewModel.organizerEvents.value.count { it.organizerId == currentOrgId }
    }
    var showSubscriptionDialog by remember { mutableStateOf(false) }

    LaunchedEffect(createdEventsCount, isSubscribed, eventId) {
        if (eventId == null && createdEventsCount >= 3 && !isSubscribed) {
            showSubscriptionDialog = true
        }
    }

    if (showSubscriptionDialog) {
        ConfirmDialog(
            title = stringResource(R.string.free_limit_reached),
            message = stringResource(R.string.free_limit_message),
            confirmText = stringResource(R.string.subscribe_via_chapa),
            cancelText = stringResource(R.string.go_back),
            onConfirm = {
                showSubscriptionDialog = false
                onRequireSubscription()
            },
            onDismiss = {
                showSubscriptionDialog = false
                onBack()
            }
        )
    }

    // --- State Variables ---
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var showMapPicker by remember { mutableStateOf(false) }
    var price by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var existingImageUrl by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("published") }
    var createdAt by remember { mutableStateOf(0L) }
    var isEditEventLoaded by remember(eventId) { mutableStateOf(eventId == null) }

    // --- Field Error States ---
    var titleError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var capacityError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }

    // --- Category Dropdown State ---
    val categories = listOf("Concerts", "Culture", "Seminars", "Festivals", "Sports", "Exhibitions", "Other")
    var selectedCategory by remember { mutableStateOf(categories[0]) }
    var expanded by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }

    // --- Date Picker State ---
    val datePickerState = rememberDatePickerState()
    var showDatePicker by remember { mutableStateOf(false) }

    // --- Time Picker State ---
    val timePickerState = rememberTimePickerState(initialHour = 10, initialMinute = 0, is24Hour = false)
    var showTimePicker by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    // Map Location Picker Dialog UI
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

    // Edit Mode logic
    LaunchedEffect(eventId, currentOrgId) {
        if (eventId != null && currentOrgId.isNotBlank()) {
            eventViewModel.fetchOrganizerEvents(currentOrgId)
        }
    }

    LaunchedEffect(eventId, eventViewModel.organizerEvents.value, eventViewModel.events.value) {
        if (!eventId.isNullOrBlank()) {
            val event = (eventViewModel.organizerEvents.value + eventViewModel.events.value)
                .firstOrNull { it.id == eventId }
            if (event != null) {
                isEditEventLoaded = true
                title = event.title
                description = event.description
                location = event.location
                latitude = event.latitude
                longitude = event.longitude
                price = event.price
                capacity = event.capacity
                dateText = event.date
                timeText = event.time
                selectedCategory = if (event.category.isNotBlank()) event.category else categories[0]
                existingImageUrl = event.imageUrl
                status = if (event.status.equals("published", ignoreCase = true) ||
                    event.status.equals("approved", ignoreCase = true)
                ) "published" else "draft"
                createdAt = event.createdAt
            } else {
                FirebaseFirestore.getInstance().collection("events").document(eventId)
                    .get()
                    .addOnSuccessListener { doc ->
                        val docEvent = doc.toObject(Event::class.java)?.copy(id = doc.id)
                        docEvent?.let {
                            isEditEventLoaded = true
                            title = it.title
                            description = it.description
                            location = it.location
                            latitude = it.latitude
                            longitude = it.longitude
                            price = it.price
                            capacity = it.capacity
                            dateText = it.date
                            timeText = it.time
                            selectedCategory = if (it.category.isNotBlank()) it.category else categories[0]
                            existingImageUrl = it.imageUrl
                            status = if (it.status.equals("published", ignoreCase = true) ||
                                it.status.equals("approved", ignoreCase = true)
                            ) "published" else "draft"
                            createdAt = it.createdAt
                        }
                    }
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? -> selectedImageUri = uri }

    // Date Picker Dialog UI
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val date = datePickerState.selectedDateMillis?.let {
                        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it))
                    } ?: ""
                    dateText = date
                    dateError = null
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) { DatePicker(state = datePickerState) }
    }

    // Time Picker Dialog UI
    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val hour = timePickerState.hour
                    val minute = timePickerState.minute
                    val amPm = if (hour >= 12) "PM" else "AM"
                    val hour12 = when {
                        hour == 0 -> 12
                        hour > 12 -> hour - 12
                        else -> hour
                    }
                    val minuteStr = String.format(Locale.getDefault(), "%02d", minute)
                    timeText = "$hour12:$minuteStr $amPm"
                    timeError = null
                    showTimePicker = false
                }) { Text(stringResource(R.string.ok), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    TimePicker(state = timePickerState)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (eventId == null) stringResource(R.string.create_new_event) else stringResource(R.string.update_event),
                onBackClick = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // IMAGE PICKER SECTION
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { imagePickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (selectedImageUri != null || existingImageUrl.isNotEmpty()) {
                    AsyncImage(
                        model = selectedImageUri ?: existingImageUrl,
                        contentDescription = "Poster",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.add_event_poster),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            // EVENT TITLE
            AppTextField(
                value = title,
                onValueChange = { title = it; titleError = null },
                label = stringResource(R.string.event_title),
                placeholder = "Event Title",
                isError = titleError != null,
                errorMessage = titleError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            // CATEGORY DROPDOWN
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                AppTextField(
                    value = selectedCategory,
                    onValueChange = {},
                    label = stringResource(R.string.category),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category) },
                            onClick = {
                                selectedCategory = category
                                expanded = false
                            }
                        )
                    }
                }
            }

            // STATUS DROPDOWN
            ExposedDropdownMenuBox(
                expanded = statusExpanded,
                onExpandedChange = { statusExpanded = !statusExpanded }
            ) {
                AppTextField(
                    value = status.replaceFirstChar { it.uppercase() },
                    onValueChange = {},
                    label = stringResource(R.string.event_status),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = statusExpanded,
                    onDismissRequest = { statusExpanded = false }
                ) {
                    listOf("published", "draft").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.replaceFirstChar { it.uppercase() }) },
                            onClick = {
                                status = option
                                statusExpanded = false
                            }
                        )
                    }
                }
            }

            // DATE & TIME ROW
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AppTextField(
                    value = dateText,
                    onValueChange = {},
                    label = stringResource(R.string.event_date),
                    isError = dateError != null,
                    errorMessage = dateError,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Date")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                AppTextField(
                    value = timeText,
                    onValueChange = {},
                    label = stringResource(R.string.event_time),
                    isError = timeError != null,
                    errorMessage = timeError,
                    trailingIcon = {
                        IconButton(onClick = { showTimePicker = true }) {
                            Icon(Icons.Default.AccessTime, contentDescription = "Pick Time")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // PRICE & CAPACITY ROW
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AppTextField(
                    value = price,
                    onValueChange = { price = it; priceError = null },
                    label = stringResource(R.string.price_etb),
                    isError = priceError != null,
                    errorMessage = priceError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f)
                )

                AppTextField(
                    value = capacity,
                    onValueChange = { capacity = it; capacityError = null },
                    label = stringResource(R.string.capacity),
                    isError = capacityError != null,
                    errorMessage = capacityError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f)
                )
            }

            // LOCATION & MAP PICKER
            AppTextField(
                value = location,
                onValueChange = { location = it; locationError = null },
                label = stringResource(R.string.venue_location),
                isError = locationError != null,
                errorMessage = locationError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            SecondaryButton(
                text = if (latitude != null && longitude != null)
                    "Coordinates Set (${String.format(Locale.getDefault(), "%.4f, %.4f", latitude, longitude)})"
                else
                    "Select Pin on Map",
                icon = Icons.Default.Map,
                onClick = { showMapPicker = true },
                modifier = Modifier.fillMaxWidth()
            )

            AppTextField(
                value = description,
                onValueChange = { description = it; descriptionError = null },
                label = stringResource(R.string.description),
                singleLine = false,
                maxLines = 4,
                isError = descriptionError != null,
                errorMessage = descriptionError
            )

            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.error)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            PrimaryButton(
                text = when {
                    eventId != null -> stringResource(R.string.save_changes)
                    status == "draft" -> "Save Draft"
                    else -> "Publish Event"
                },
                isLoading = isLoading,
                onClick = {
                    if (eventId == null && createdEventsCount >= 3 && !isSubscribed) {
                        showSubscriptionDialog = true
                        return@PrimaryButton
                    }

                    var valid = true

                    if (title.isBlank() || title.length < 3) {
                        titleError = "Title must be at least 3 characters"
                        valid = false
                    }
                    if (dateText.isBlank()) {
                        dateError = "Please select a date"
                        valid = false
                    } else if (!isDateNotInPast(dateText)) {
                        dateError = "Event date cannot be in the past"
                        valid = false
                    }
                    if (timeText.isBlank()) {
                        timeError = "Please select event time"
                        valid = false
                    }
                    val priceVal = price.toDoubleOrNull()
                    if (price.isBlank() || priceVal == null || priceVal < 0) {
                        priceError = "Enter a valid non-negative price"
                        valid = false
                    }
                    val capVal = capacity.toIntOrNull()
                    if (capacity.isBlank() || capVal == null || capVal <= 0) {
                        capacityError = "Enter a valid capacity (> 0)"
                        valid = false
                    }
                    if (location.isBlank()) {
                        locationError = "Location is required"
                        valid = false
                    }
                    if (description.isBlank() || description.length < 10) {
                        descriptionError = "Description must be at least 10 characters"
                        valid = false
                    }

                    if (!valid) {
                        errorMessage = "Please correct the validation errors above before saving."
                        return@PrimaryButton
                    }

                    isLoading = true
                    errorMessage = ""

                    val saveAction: (String) -> Unit = { imageUrl ->
                        val eventToSave = Event(
                            id = eventId ?: "",
                            title = title,
                            description = description,
                            location = location,
                            latitude = latitude,
                            longitude = longitude,
                            date = dateText,
                            time = timeText,
                            price = price,
                            capacity = capacity,
                            imageUrl = imageUrl,
                            organizerId = currentOrgId,
                            category = selectedCategory,
                            status = status,
                            createdAt = createdAt
                        )

                        if (eventId == null) {
                            eventViewModel.addEvent(
                                eventToSave,
                                onSuccess = {
                                    isLoading = false
                                    Toast.makeText(
                                        context,
                                        if (status == "published") context.getString(R.string.event_published) else context.getString(R.string.event_saved_draft),
                                        Toast.LENGTH_LONG
                                    ).show()
                                    onSuccess()
                                },
                                onError = {
                                    isLoading = false
                                    errorMessage = it
                                    Toast.makeText(context, context.getString(R.string.error_message, it), Toast.LENGTH_SHORT).show()
                                }
                            )
                        } else {
                            eventViewModel.updateEvent(
                                eventToSave,
                                onSuccess = {
                                    isLoading = false
                                    Toast.makeText(context, "Event updated!", Toast.LENGTH_LONG).show()
                                    onSuccess()
                                },
                                onError = {
                                    isLoading = false
                                    errorMessage = it
                                    Toast.makeText(context, "Update failed: $it", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    if (selectedImageUri != null) {
                        authViewModel.uploadImage(context, selectedImageUri!!) { url ->
                            if (url != null) {
                                saveAction(url)
                            } else {
                                isLoading = false
                                errorMessage = "Image upload failed. Please try again."
                                Toast.makeText(context, "Image upload failed!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        saveAction(existingImageUrl)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
