package com.org.debrebirhan.eventpulse.ui

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.data.Booking
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.ui.components.*
import com.org.debrebirhan.eventpulse.ui.theme.IvoryLight
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel
import com.org.debrebirhan.eventpulse.viewmodel.TicketValidationResult
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@ExperimentalGetImage
@Composable
fun QRScannerScreen(
    eventViewModel: EventViewModel,
    authViewModel: AuthViewModel,
    initialEventId: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentUserId = authViewModel.currentUserId ?: ""

    // Fetch organizer events for event selector
    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotEmpty()) {
            eventViewModel.fetchOrganizerEvents(currentUserId)
        }
    }

    val organizerEvents = eventViewModel.organizerEvents.value
    val initialEvent = remember(organizerEvents, initialEventId) {
        organizerEvents.find { it.id == initialEventId }
    }

    var selectedEvent by remember { mutableStateOf<Event?>(initialEvent) }
    var eventDropdownExpanded by remember { mutableStateOf(false) }

    // Camera permission state
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, "Camera permission is required to scan QR codes.", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Torch / Flashlight state
    var isFlashOn by remember { mutableStateOf(false) }
    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }

    // Validation & Scan Result State
    var validationResult by remember { mutableStateOf<TicketValidationResult>(TicketValidationResult.Idle) }
    var isScanActive by remember { mutableStateOf(true) }

    // Manual input dialog
    var showManualInputDialog by remember { mutableStateOf(false) }
    var manualInputCode by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Organizer QR Scanner",
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            isFlashOn = !isFlashOn
                            cameraControl?.enableTorch(isFlashOn)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Toggle Torch",
                            tint = IvoryLight
                        )
                    }
                }
            )
        }
    ) { paddingValues ->

        if (!hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Camera Access Required",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "HahuEvents needs camera permission to scan attendee QR codes and process check-ins.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    PrimaryButton(
                        text = "Grant Camera Permission",
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Live Camera Preview
                CameraPreviewView(
                    isScanActive = isScanActive && validationResult is TicketValidationResult.Idle,
                    onQrCodeDetected = { rawQr ->
                        if (isScanActive && validationResult is TicketValidationResult.Idle) {
                            isScanActive = false
                            eventViewModel.verifyAndCheckInTicket(
                                inputCode = rawQr,
                                targetEventId = selectedEvent?.id,
                                targetEventTitle = selectedEvent?.title
                            ) { result ->
                                validationResult = result
                            }
                        }
                    },
                    onCameraControlReady = { control ->
                        cameraControl = control
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Scanner Viewfinder Overlay
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Checking in for:",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                                Text(
                                    text = selectedEvent?.title ?: "All My Events (Auto-Detect)",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                            if (organizerEvents.isNotEmpty()) {
                                Box {
                                    IconButton(onClick = { eventDropdownExpanded = true }) {
                                        Icon(
                                            Icons.Default.FilterList,
                                            contentDescription = "Filter Event",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = eventDropdownExpanded,
                                        onDismissRequest = { eventDropdownExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("All My Events (Auto-Detect)", fontWeight = FontWeight.Bold) },
                                            onClick = {
                                                selectedEvent = null
                                                eventDropdownExpanded = false
                                            }
                                        )
                                        HorizontalDivider()
                                        organizerEvents.forEach { event ->
                                            DropdownMenuItem(
                                                text = { Text(event.title) },
                                                onClick = {
                                                    selectedEvent = event
                                                    eventDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Square Viewfinder Box
                    Box(
                        modifier = Modifier
                            .size(260.dp)
                            .border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Position QR Code in frame",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SecondaryButton(
                                text = "Enter Code Manually",
                                icon = Icons.Default.Keyboard,
                                onClick = { showManualInputDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Scan Result Dialog/Overlay
                when (val result = validationResult) {
                    is TicketValidationResult.Validating -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingState(message = "Validating Ticket...")
                        }
                    }

                    is TicketValidationResult.Valid -> {
                        ResultDialog(
                            title = "VALID TICKET",
                            message = result.message,
                            booking = result.booking,
                            status = "approved",
                            onScanNext = {
                                validationResult = TicketValidationResult.Idle
                                isScanActive = true
                            }
                        )
                    }

                    is TicketValidationResult.AlreadyUsed -> {
                        val formatTime = remember(result.checkedInAt) {
                            if (result.checkedInAt != null && result.checkedInAt > 0) {
                                SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(result.checkedInAt))
                            } else null
                        }
                        ResultDialog(
                            title = "ALREADY CHECKED IN!",
                            message = "DUPLICATE TICKET WARNING\nThis ticket has already been used for entry." +
                                    if (formatTime != null) "\nChecked in on: $formatTime" else "",
                            booking = result.booking,
                            status = "pending",
                            onScanNext = {
                                validationResult = TicketValidationResult.Idle
                                isScanActive = true
                            }
                        )
                    }

                    is TicketValidationResult.Expired -> {
                        ResultDialog(
                            title = "TICKET EXPIRED!",
                            message = "EXPIRED TICKET WARNING\nThis ticket cannot be used for check-in because the event date (${result.eventDate}) has already passed.",
                            booking = result.booking,
                            status = "rejected",
                            onScanNext = {
                                validationResult = TicketValidationResult.Idle
                                isScanActive = true
                            }
                        )
                    }

                    is TicketValidationResult.Invalid -> {
                        ResultDialog(
                            title = "INVALID TICKET",
                            message = result.reason,
                            booking = null,
                            status = "rejected",
                            onScanNext = {
                                validationResult = TicketValidationResult.Idle
                                isScanActive = true
                            }
                        )
                    }

                    TicketValidationResult.Idle -> {}
                }
            }
        }
    }

    if (showManualInputDialog) {
        ConfirmDialog(
            title = "Manual Check-in",
            message = "Enter Booking ID or Ticket Code below to verify entry.",
            confirmText = "Submit & Verify",
            cancelText = stringResource(R.string.cancel),
            onConfirm = {
                val codeToSubmit = manualInputCode
                showManualInputDialog = false
                manualInputCode = ""
                isScanActive = false
                eventViewModel.verifyAndCheckInTicket(
                    inputCode = codeToSubmit,
                    targetEventId = selectedEvent?.id,
                    targetEventTitle = selectedEvent?.title
                ) { result ->
                    validationResult = result
                }
            },
            onDismiss = { showManualInputDialog = false }
        )
    }
}

@Composable
private fun ResultDialog(
    title: String,
    message: String,
    booking: Booking?,
    status: String,
    onScanNext: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatusBadge(status = status)

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    textAlign = TextAlign.Center
                )

                if (booking != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Event: ${booking.eventTitle}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Text(
                            text = "Booking ID: ${booking.bookingId.take(12)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Text(
                            text = "Price: ${booking.price} ETB",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                PrimaryButton(
                    text = "Scan Next Ticket",
                    onClick = onScanNext,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@ExperimentalGetImage
@Composable
private fun CameraPreviewView(
    isScanActive: Boolean,
    onQrCodeDetected: (String) -> Unit,
    onCameraControlReady: (CameraControl) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val isProcessingFrame = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    LaunchedEffect(isScanActive) {
        if (isScanActive) {
            isProcessingFrame.set(false)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                val barcodeScanner = BarcodeScanning.getClient(
                    BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .build()
                )

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null && isScanActive && !isProcessingFrame.get()) {
                        val image = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )
                        barcodeScanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                for (barcode in barcodes) {
                                    val rawValue = barcode.rawValue
                                    if (!rawValue.isNullOrBlank()) {
                                        if (isProcessingFrame.compareAndSet(false, true)) {
                                            onQrCodeDetected(rawValue)
                                        }
                                        break
                                    }
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        imageProxy.close()
                    }
                }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                    onCameraControlReady(camera.cameraControl)
                } catch (e: Exception) {
                    Log.e("CameraPreviewView", "Camera binding failed", e)
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = modifier
    )
}
