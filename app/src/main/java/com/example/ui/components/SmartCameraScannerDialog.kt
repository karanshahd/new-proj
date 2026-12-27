package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.scanner.OnDeviceScanParsers
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

enum class SmartScannerMode(
    val title: String,
    val subtitle: String,
    val isLiveBarcode: Boolean
) {
    FOOD_BARCODE(
        title = "Scan Food Barcode",
        subtitle = "Align barcode inside the frame for instant 1-tap lookup",
        isLiveBarcode = true
    ),
    NUTRITION_LABEL(
        title = "Scan Nutrition Facts",
        subtitle = "Frame the Nutrition Facts table clearly and tap Capture",
        isLiveBarcode = false
    ),
    RECEIPT_OR_BILL(
        title = "Scan Receipt or Bill",
        subtitle = "Frame the merchant & total clearly and tap Capture",
        isLiveBarcode = false
    ),
    FRIEND_QR(
        title = "Scan Friend QR Code",
        subtitle = "Point at a friend's Dayleaf QR card to add or update them",
        isLiveBarcode = true
    )
}

/**
 * Reusable on-device CameraX + ML Kit full-screen scanner dialog.
 * Supports live barcode/QR detection, high-res OCR capture for nutrition labels & receipts,
 * zero-permission Android Photo Picker fallback, and manual code entry fallback.
 */
@Composable
fun SmartCameraScannerDialog(
    mode: SmartScannerMode,
    onDismiss: () -> Unit,
    onBarcodeDetected: (String) -> Unit = {},
    onTextRecognized: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showManualInput by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }
    val barcodeConsumed = remember { AtomicBoolean(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessing = true
            statusMessage = "Analyzing photo on device…"
            scope.launch {
                if (mode.isLiveBarcode) {
                    val codes = OnDeviceScanParsers.scanBarcodesFromUri(context, uri)
                    isProcessing = false
                    if (codes.isNotEmpty()) {
                        onBarcodeDetected(codes.first())
                    } else {
                        statusMessage = "No barcode or QR code found in that photo. Try a sharper image or enter code manually."
                    }
                } else {
                    val text = OnDeviceScanParsers.recognizeTextFromUri(context, uri)
                    isProcessing = false
                    if (text.isNotBlank()) {
                        onTextRecognized(text)
                    } else {
                        statusMessage = "Could not read clear text from that photo. Try better lighting or closer framing."
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                if (hasCameraPermission && !showManualInput) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                runCatching {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                                    cameraProvider.unbindAll()

                                    if (mode.isLiveBarcode) {
                                        val options = BarcodeScannerOptions.Builder()
                                            .setBarcodeFormats(
                                                Barcode.FORMAT_EAN_13,
                                                Barcode.FORMAT_EAN_8,
                                                Barcode.FORMAT_UPC_A,
                                                Barcode.FORMAT_UPC_E,
                                                Barcode.FORMAT_CODE_128,
                                                Barcode.FORMAT_QR_CODE
                                            )
                                            .build()
                                        val scanner = BarcodeScanning.getClient(options)
                                        val analyzer = ImageAnalysis.Builder()
                                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                            .build()
                                        analyzer.setAnalyzer(cameraExecutor) { proxy ->
                                            processBarcodeFrame(
                                                proxy = proxy,
                                                scanner = scanner,
                                                consumed = barcodeConsumed
                                            ) { value ->
                                                previewView.post { onBarcodeDetected(value) }
                                            }
                                        }
                                        cameraRef = cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            selector,
                                            preview,
                                            analyzer
                                        )
                                    } else {
                                        val capture = ImageCapture.Builder()
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                        imageCaptureRef = capture
                                        cameraRef = cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            selector,
                                            preview,
                                            capture
                                        )
                                    }
                                }.onFailure { err ->
                                    Log.w("SmartScanner", "Camera binding failed: ${err.message}")
                                    statusMessage = "Camera preview unavailable on this device. Use Scan from Photo below."
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        }
                    )

                    // Viewfinder guide overlay
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(0.84f)
                            .height(if (mode.isLiveBarcode) 210.dp else 320.dp)
                            .background(Color.Transparent, RoundedCornerShape(26.dp))
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = Color.Transparent,
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(2.5.dp, Color.White.copy(alpha = 0.88f))
                        ) {}
                    }
                } else {
                    // Permission denied or manual entry fallback
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (showManualInput) Icons.Default.Keyboard else Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (showManualInput) {
                                        if (mode == SmartScannerMode.FRIEND_QR) "Paste Friend Snapshot Code" else "Enter Barcode Number"
                                    } else {
                                        "Camera Access Optional"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                if (showManualInput) {
                                    OutlinedTextField(
                                        value = manualCode,
                                        onValueChange = { manualCode = it },
                                        label = {
                                            Text(
                                                if (mode == SmartScannerMode.FRIEND_QR) "Dayleaf share code"
                                                else "EAN / UPC barcode digits"
                                            )
                                        },
                                        singleLine = mode != SmartScannerMode.FRIEND_QR,
                                        maxLines = 4,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("scanner_manual_code_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (hasCameraPermission) {
                                            OutlinedButton(onClick = { showManualInput = false }) {
                                                Text("Back to Camera")
                                            }
                                        }
                                        Button(
                                            enabled = manualCode.trim().isNotEmpty(),
                                            onClick = { onBarcodeDetected(manualCode.trim()) },
                                            modifier = Modifier.testTag("scanner_manual_submit_button")
                                        ) {
                                            Text("Use Code")
                                        }
                                    }
                                } else {
                                    Text(
                                        "Allow camera access to scan live, or choose an existing photo from your gallery with zero storage permissions.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                                            Text("Enable Camera")
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        ) {
                                            Text("Pick Photo")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("scanner_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close scanner", tint = Color.White)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            mode.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            mode.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                    }
                    if (hasCameraPermission && !showManualInput) {
                        IconButton(
                            onClick = {
                                val next = !torchEnabled
                                torchEnabled = next
                                cameraRef?.cameraControl?.enableTorch(next)
                            },
                            modifier = Modifier.testTag("scanner_torch_button")
                        ) {
                            Icon(
                                if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Toggle flashlight",
                                tint = Color.White
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                }

                // Bottom Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    statusMessage?.let { msg ->
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (isProcessing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Text("Reading on device…", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("scanner_pick_photo_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("From Photo")
                        }

                        if (!mode.isLiveBarcode && hasCameraPermission && !showManualInput) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    val capture = imageCaptureRef
                                    if (capture == null || isProcessing) return@Surface
                                    isProcessing = true
                                    statusMessage = "Capturing & reading text on device…"
                                    val tempFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
                                    val output = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                                    capture.takePicture(
                                        output,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                scope.launch {
                                                    val text = withContext(Dispatchers.IO) {
                                                        val bmp = BitmapFactory.decodeFile(tempFile.absolutePath)
                                                        tempFile.delete()
                                                        if (bmp != null) {
                                                            OnDeviceScanParsers.recognizeTextFromBitmap(bmp)
                                                        } else ""
                                                    }
                                                    isProcessing = false
                                                    if (text.isNotBlank()) {
                                                        onTextRecognized(text)
                                                    } else {
                                                        statusMessage = "No readable text found. Hold steady and try again."
                                                    }
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                tempFile.delete()
                                                isProcessing = false
                                                statusMessage = "Capture failed. Try again or use From Photo."
                                            }
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .size(64.dp)
                                    .testTag("scanner_capture_button")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        Icons.Default.CameraAlt,
                                        contentDescription = "Capture and read",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        if (mode.isLiveBarcode) {
                            FilledTonalButton(
                                onClick = { showManualInput = !showManualInput },
                                modifier = Modifier.testTag("scanner_manual_toggle_button")
                            ) {
                                Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (showManualInput) "Camera" else "Enter Code")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processBarcodeFrame(
    proxy: ImageProxy,
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    consumed: AtomicBoolean,
    onFound: (String) -> Unit
) {
    val mediaImage = proxy.image
    if (mediaImage == null || consumed.get()) {
        proxy.close()
        return
    }
    val inputImage = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
    scanner.process(inputImage)
        .addOnSuccessListener { barcodes ->
            val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.trim()
            if (raw != null && consumed.compareAndSet(false, true)) {
                onFound(raw)
            }
        }
        .addOnCompleteListener {
            proxy.close()
        }
}
