package com.org.debrebirhan.eventpulse.ui

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlin.OptIn
import androidx.camera.core.*
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.org.debrebirhan.eventpulse.data.Event
import com.org.debrebirhan.eventpulse.viewmodel.AuthViewModel
import com.org.debrebirhan.eventpulse.viewmodel.EventViewModel
import com.org.debrebirhan.eventpulse.viewmodel.TicketValidationResult
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors
import androidx.compose.material3.ExperimentalMaterial3Api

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
    val eventPulseOrange = Color(0xFFD35400)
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
            TopAppBar(
                title = { Text("Organizer QR Scanner", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            isFlashOn = !isFlashOn
                            cameraControl?.enableTorch(isFlashOn)
                        }
                    ) {
                        Icon(
                            imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Toggle Torch",
                            tint = if (isFlashOn) Color.Yellow else Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = eventPulseOrange)
            )
        }
    ) { paddingValues ->

        if (!hasCameraPermission) {
            // Permission Denied View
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
                        modifier = Modifier.size(72.dp),
                        tint = eventPulseOrange
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Camera Access Required",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "EventPulse needs camera permission to scan attendee QR codes and process check-ins.",
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = eventPulseOrange)
                    ) {
                        Text("Grant Camera Permission", color = Color.White)
                    }
                }
            }
        } else {
            // Camera Scanner Screen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // 1. Live Camera Preview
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

                // 2. Scanner Viewfinder Overlay
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Bar: Event Filter Selection
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f)),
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
                                Text("Checking in for:", fontSize = 11.sp, color = Color.LightGray)
                                Text(
                                    selectedEvent?.title ?: "All My Events (Auto-Detect)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            if (organizerEvents.isNotEmpty()) {
                                Box {
                                    IconButton(onClick = { eventDropdownExpanded = true }) {
                                        Icon(Icons.Default.FilterList, contentDescription = "Filter Event", tint = Color.White)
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

                    // Square Viewfinder Target Box
                    Box(
                        modifier = Modifier
                            .size(260.dp)
                            .border(3.dp, eventPulseOrange, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Position QR Code in frame",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Bottom Action Panel
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showManualInputDialog = true }
                            ) {
                                Icon(Icons.Default.Keyboard, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Enter Code Manually", color = Color.White)
                            }
                        }
                    }
                }

                // 3. Scan Result Dialog/Overlay
                when (val result = validationResult) {
                    is TicketValidationResult.Validating -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(color = eventPulseOrange)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("Validating Ticket...", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        }
                    }

                    is TicketValidationResult.Valid -> {
                        ResultDialog(
                            title = "VALID TICKET",
                            message = result.message,
                            booking = result.booking,
                            containerColor = Color(0xFF1B5E20),
                            icon = Icons.Default.CheckCircle,
                            iconColor = Color(0xFF4CAF50),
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
                            containerColor = Color(0xFFE65100),
                            icon = Icons.Default.Warning,
                            iconColor = Color(0xFFFF9800),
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
                            containerColor = Color(0xFFB71C1C),
                            icon = Icons.Default.Cancel,
                            iconColor = Color(0xFFEF5350),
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

    // Manual Code Entry Dialog
    if (showManualInputDialog) {
        AlertDialog(
            onDismissRequest = { showManualInputDialog = false },
            title = { Text("Manual Check-in", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter Booking ID or Ticket Code (e.g., Ticket:abc123xyz or doc ID):", fontSize = 13.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = manualInputCode,
                        onValueChange = { manualInputCode = it },
                        label = { Text("Booking / Ticket ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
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
                    colors = ButtonDefaults.buttonColors(containerColor = eventPulseOrange)
                ) {
                    Text("Submit & Verify", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualInputDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ResultDialog(
    title: String,
    message: String,
    booking: com.org.debrebirhan.eventpulse.data.Booking?,
    containerColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    onScanNext: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(48.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = message,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )

                if (booking != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text("Event: ${booking.eventTitle}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Booking ID: ${booking.bookingId.take(12)}", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        Text("Price: ${booking.price} ETB", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onScanNext,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Scan Next Ticket", color = containerColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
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
