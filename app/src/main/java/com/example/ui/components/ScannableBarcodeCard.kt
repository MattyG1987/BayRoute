package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.scanner.BarcodeCodec
import com.example.scanner.BarcodeSymbology
import com.example.scanner.EncodedBarcode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.rememberAdaptiveLayoutSpec

@Composable
fun ScannableBarcodeCard(
    rawCode: String,
    itemName: String,
    modifier: Modifier = Modifier,
) {
    val adaptive = rememberAdaptiveLayoutSpec()
    val availableFormats = remember(rawCode) { BarcodeCodec.availableSymbologies(rawCode) }
    var selectedSymbology by remember(rawCode) {
        mutableStateOf(BarcodeCodec.preferredSymbology(rawCode))
    }
    val encoded = remember(rawCode, selectedSymbology) {
        BarcodeCodec.encode(rawCode, selectedSymbology)
    }
    var showFullScreen by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("scannable_barcode_card"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "SCAN TO ADD TO CUSTOMER'S CART",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Hold up to POS register or handheld scanner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = { showFullScreen = true },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("barcode_fullscreen_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "Enlarge barcode for register scanner",
                    )
                }
            }

            // Always render on pure #FFFFFF white background with #000000 bars so optical scanners work even in Dark Mode
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFD6DCE5)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showFullScreen = true }
                    .testTag("barcode_canvas_container"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BarcodeVectorCanvas(
                        encoded = encoded,
                        barHeight = adaptive.barcodeHeight,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = encoded.displayText,
                        color = Color.Black,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${encoded.symbology.label} • Tap to enlarge",
                        color = Color(0xFF475569),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            // Symbology switcher chips for different register / handheld scanner compatibility
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableFormats.forEach { format ->
                    FilterChip(
                        selected = format == selectedSymbology,
                        onClick = { selectedSymbology = format },
                        label = { Text(format.label) },
                        modifier = Modifier.testTag("symbology_chip_${format.name}"),
                    )
                }
            }
        }
    }

    if (showFullScreen) {
        Dialog(
            onDismissRequest = { showFullScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(20.dp),
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(if (adaptive.isCompactHeight) 14.dp else 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (adaptive.isCompactHeight) 8.dp else 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = itemName,
                                color = Color.Black,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${encoded.symbology.label} • POS Register Scan View",
                                color = Color(0xFF475569),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        IconButton(
                            onClick = { showFullScreen = false },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close enlarged barcode",
                                tint = Color.Black,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(vertical = 12.dp),
                    ) {
                        BarcodeVectorCanvas(
                            encoded = encoded,
                            barHeight = if (adaptive.isCompactHeight) 96.dp else 140.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Text(
                        text = encoded.displayText,
                        color = Color.Black,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
fun BarcodeVectorCanvas(
    encoded: EncodedBarcode,
    barHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .height(barHeight),
    ) {
        val modules = encoded.modules
        if (modules.isEmpty()) return@Canvas

        // Quiet zone: at least 10 modules on left & right for reliable optical scanning
        val quietModules = 10
        val totalModules = modules.size + quietModules * 2
        val moduleWidth = size.width / totalModules.toFloat()
        val startX = quietModules * moduleWidth
        val bearerThickness = if (encoded.hasBearerBars) (size.height * 0.08f).coerceAtLeast(3f) else 0f
        val barTop = bearerThickness
        val effectiveBarHeight = (size.height - bearerThickness * 2f).coerceAtLeast(10f)

        // Draw crisp white quiet background
        drawRect(color = Color.White)

        if (encoded.hasBearerBars) {
            drawRect(
                color = Color.Black,
                topLeft = Offset(startX - moduleWidth * 2f, 0f),
                size = Size(modules.size * moduleWidth + moduleWidth * 4f, bearerThickness),
            )
            drawRect(
                color = Color.Black,
                topLeft = Offset(startX - moduleWidth * 2f, size.height - bearerThickness),
                size = Size(modules.size * moduleWidth + moduleWidth * 4f, bearerThickness),
            )
        }

        // Coalesce contiguous black runs into single rectangles to avoid subpixel anti-alias gaps
        var i = 0
        while (i < modules.size) {
            if (modules[i]) {
                val runStart = i
                while (i < modules.size && modules[i]) {
                    i++
                }
                val runCount = i - runStart
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(startX + runStart * moduleWidth, barTop),
                    size = Size(runCount * moduleWidth + 0.35f, effectiveBarHeight),
                )
            } else {
                i++
            }
        }
    }
}
