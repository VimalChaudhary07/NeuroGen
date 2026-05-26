package com.vimalchaudhary07.neurogenai.ui.util

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AdaptiveLayout(
    val screenWidthDp: Dp,
    val isCompact: Boolean,   // < 600dp  phones portrait
    val isMedium: Boolean,    // 600-840dp phones landscape / small tablets
    val isExpanded: Boolean,  // > 840dp  tablets / foldables
    val horizontalPadding: Dp,
    val contentMaxWidth: Dp,
    val cardPadding: Dp,
)

@Composable
fun rememberAdaptiveLayout(): AdaptiveLayout {
    val config = LocalConfiguration.current
    val widthDp = config.screenWidthDp.dp
    val isCompact = widthDp < 600.dp
    val isMedium = widthDp in 600.dp..840.dp
    val isExpanded = widthDp > 840.dp
    return AdaptiveLayout(
        screenWidthDp = widthDp,
        isCompact = isCompact,
        isMedium = isMedium,
        isExpanded = isExpanded,
        horizontalPadding = when {
            isExpanded -> 48.dp
            isMedium -> 32.dp
            else -> 20.dp
        },
        contentMaxWidth = when {
            isExpanded -> 720.dp
            isMedium -> 560.dp
            else -> widthDp
        },
        cardPadding = when {
            isExpanded -> 20.dp
            isMedium -> 16.dp
            else -> 12.dp
        },
    )
}

@Composable
fun adaptiveContentPadding(
    top: Dp = 16.dp,
    bottom: Dp = 32.dp,
): PaddingValues {
    val layout = rememberAdaptiveLayout()
    return PaddingValues(
        start = layout.horizontalPadding,
        end = layout.horizontalPadding,
        top = top,
        bottom = bottom,
    )
}
