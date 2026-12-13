package com.example.ui.theme

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AdaptiveLayoutSpec(
    val totalScreenWidthDp: Dp = 411.dp,
    val totalScreenHeightDp: Dp = 915.dp,
    val smallestScreenWidthDp: Dp = 411.dp,
    val availableWidthDp: Dp = 411.dp,
    val availableHeightDp: Dp = 915.dp,
    val orientation: Int = Configuration.ORIENTATION_PORTRAIT,
    val isLandscape: Boolean = false,
    val isTabletDevice: Boolean = false,
    val isCompactHeight: Boolean = false,
    val useNavRail: Boolean = false,
    val useSideBySidePanes: Boolean = false,
    val useExpandedMasterDetail: Boolean = false,
    val useStackedTabletPortrait: Boolean = false,
    val sidePaneWidth: Dp = 320.dp,
    val inspectorPaneWidth: Dp = 330.dp,
    val headerHorizontalPadding: Dp = 16.dp,
    val headerVerticalPadding: Dp = 10.dp,
    val contentPadding: Dp = 16.dp,
    val barcodeHeight: Dp = 86.dp,
    val compactInspectorMaxHeight: Dp = 270.dp,
    val controlScale: Float = 1.0f,
    val menuScale: Float = 1.0f,
) {
    fun scaledControl(
        base: Dp,
        minDp: Dp = base * 0.85f,
        maxDp: Dp = base * 1.35f,
    ): Dp {
        val factor = controlScale.coerceIn(0.85f, 1.35f)
        return (base * factor).coerceIn(minDp, maxDp)
    }
}

val LocalAdaptiveLayout = compositionLocalOf { AdaptiveLayoutSpec() }

@Composable
fun rememberAdaptiveLayoutSpec(
    availableWidth: Dp? = null,
    availableHeight: Dp? = null,
    controlScale: Float = 1.0f,
    menuScale: Float = 1.0f,
): AdaptiveLayoutSpec {
    val config = LocalConfiguration.current
    val totalWidth = config.screenWidthDp.coerceAtLeast(320).dp
    val totalHeight = config.screenHeightDp.coerceAtLeast(320).dp
    val smallestWidth = config.smallestScreenWidthDp.coerceAtLeast(320).dp

    val paneWidth = availableWidth ?: totalWidth
    val paneHeight = availableHeight ?: totalHeight

    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        (totalWidth > totalHeight && paneWidth > paneHeight)
    val isTablet = smallestWidth >= 600.dp || (totalWidth >= 600.dp && totalHeight >= 600.dp)
    val isCompactHeight = isLandscape && minOf(totalHeight, paneHeight) < 520.dp

    val useNavRail = isLandscape || totalWidth >= 600.dp
    val useSideBySide = (isLandscape && paneWidth >= 540.dp) || paneWidth >= 840.dp
    val useExpandedMasterDetail = (isLandscape && paneWidth >= 780.dp) || paneWidth >= 840.dp
    val useStackedTabletPortrait = !isLandscape && isTablet && paneWidth in 560.dp..839.dp

    val computedSidePaneWidth = (paneWidth * if (isTablet) 0.36f else 0.42f)
        .coerceIn(if (isLandscape && !isTablet) 236.dp else 280.dp, 390.dp)
    val computedInspectorWidth = (paneWidth * if (isTablet) 0.37f else 0.43f)
        .coerceIn(if (isLandscape && !isTablet) 244.dp else 290.dp, 400.dp)

    val computedCompactInspectorMaxH = (paneHeight * 0.38f).coerceIn(150.dp, 300.dp)
    val computedBarcodeHeight = when {
        isCompactHeight -> 64.dp
        isTablet -> 92.dp
        else -> 86.dp
    }

    val safeControlScale = controlScale.coerceIn(0.85f, 1.35f)
    val safeMenuScale = menuScale.coerceIn(0.85f, 1.35f)

    return AdaptiveLayoutSpec(
        totalScreenWidthDp = totalWidth,
        totalScreenHeightDp = totalHeight,
        smallestScreenWidthDp = smallestWidth,
        availableWidthDp = paneWidth,
        availableHeightDp = paneHeight,
        orientation = config.orientation,
        isLandscape = isLandscape,
        isTabletDevice = isTablet,
        isCompactHeight = isCompactHeight,
        useNavRail = useNavRail,
        useSideBySidePanes = useSideBySide,
        useExpandedMasterDetail = useExpandedMasterDetail,
        useStackedTabletPortrait = useStackedTabletPortrait,
        sidePaneWidth = computedSidePaneWidth,
        inspectorPaneWidth = computedInspectorWidth,
        headerHorizontalPadding = if (isCompactHeight) 12.dp else 16.dp,
        headerVerticalPadding = if (isCompactHeight) 6.dp else 10.dp,
        contentPadding = if (isCompactHeight) 12.dp else if (isTablet) 20.dp else 16.dp,
        barcodeHeight = computedBarcodeHeight,
        compactInspectorMaxHeight = computedCompactInspectorMaxH,
        controlScale = safeControlScale,
        menuScale = safeMenuScale,
    )
}
