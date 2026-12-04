package com.example.scanner

import android.graphics.RectF
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

@Composable
fun BarcodeScannerPreview(
    torchEnabled: Boolean,
    isScanningActive: Boolean,
    onBarcodeScanned: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val currentOnScanned by rememberUpdatedState(onBarcodeScanned)
    val currentScanningActive by rememberUpdatedState(isScanningActive)

    var lastCode by remember { mutableStateOf<String?>(null) }
    var lastTimestamp by remember { mutableLongStateOf(0L) }
    var detectedBounds by remember { mutableStateOf<RectF?>(null) }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        BarcodeScanning.getClient(options)
    }

    val cameraController = remember(context) {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
    }

    LaunchedEffect(torchEnabled) {
        runCatching { cameraController.enableTorch(torchEnabled) }
    }

    DisposableEffect(lifecycleOwner, cameraController, barcodeScanner) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        cameraController.setImageAnalysisAnalyzer(
            mainExecutor,
            MlKitAnalyzer(
                listOf(barcodeScanner),
                CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                mainExecutor,
            ) { result ->
                if (!currentScanningActive) {
                    detectedBounds = null
                    return@MlKitAnalyzer
                }
                val barcodes = result?.getValue(barcodeScanner)
                val matched = barcodes?.firstOrNull { !it.rawValue.isNullOrBlank() }
                if (matched != null) {
                    detectedBounds = matched.boundingBox?.let { RectF(it) }
                    val value = matched.rawValue?.trim().orEmpty()
                    val now = System.currentTimeMillis()
                    if (value.isNotEmpty() && (value != lastCode || now - lastTimestamp > 1800L)) {
                        lastCode = value
                        lastTimestamp = now
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnScanned(value)
                    }
                } else {
                    detectedBounds = null
                }
            },
        )
        runCatching { cameraController.bindToLifecycle(lifecycleOwner) }

        onDispose {
            runCatching {
                cameraController.clearImageAnalysisAnalyzer()
                cameraController.unbind()
                barcodeScanner.close()
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "laser_sweep")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "laser_y",
    )

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    controller = cameraController
                }
            },
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxWidth = size.width * 0.78f
            val boxHeight = (size.height * 0.38f).coerceIn(140.dp.toPx(), 230.dp.toPx())
            val left = (size.width - boxWidth) / 2f
            val top = (size.height - boxHeight) / 2f
            val corner = 18.dp.toPx()

            // Dark scrim around reticle using 4 surrounding rects for reliable transparency
            drawRect(color = Color.Black.copy(alpha = 0.45f), topLeft = Offset.Zero, size = Size(size.width, top))
            drawRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(0f, top + boxHeight),
                size = Size(size.width, size.height - (top + boxHeight)),
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(0f, top),
                size = Size(left, boxHeight),
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(left + boxWidth, top),
                size = Size(size.width - (left + boxWidth), boxHeight),
            )

            // Corner brackets
            val bracketLen = 28.dp.toPx()
            val strokePx = 4.dp.toPx()
            val bracketColor = if (detectedBounds != null) Color(0xFF52D17C) else Color(0xFFFF8F00)

            // Top-Left
            drawLine(bracketColor, Offset(left, top + bracketLen), Offset(left, top + 6f), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + 6f, top), Offset(left + bracketLen, top), strokePx, StrokeCap.Round)
            // Top-Right
            drawLine(bracketColor, Offset(left + boxWidth - bracketLen, top), Offset(left + boxWidth - 6f, top), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + boxWidth, top + 6f), Offset(left + boxWidth, top + bracketLen), strokePx, StrokeCap.Round)
            // Bottom-Left
            drawLine(bracketColor, Offset(left, top + boxHeight - bracketLen), Offset(left, top + boxHeight - 6f), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + 6f, top + boxHeight), Offset(left + bracketLen, top + boxHeight), strokePx, StrokeCap.Round)
            // Bottom-Right
            drawLine(bracketColor, Offset(left + boxWidth - bracketLen, top + boxHeight), Offset(left + boxWidth - 6f, top + boxHeight), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + boxWidth, top + boxHeight - bracketLen), Offset(left + boxWidth, top + boxHeight - 6f), strokePx, StrokeCap.Round)

            // Animated laser line when active
            if (currentScanningActive) {
                val laserY = top + boxHeight * laserProgress
                drawLine(
                    color = Color(0xFFFF6D00).copy(alpha = 0.9f),
                    start = Offset(left + 12.dp.toPx(), laserY),
                    end = Offset(left + boxWidth - 12.dp.toPx(), laserY),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Live detected barcode bounding box
            detectedBounds?.let { bounds ->
                drawRect(
                    color = Color(0xFF52D17C),
                    topLeft = Offset(bounds.left, bounds.top),
                    size = Size(bounds.width(), bounds.height()),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}
