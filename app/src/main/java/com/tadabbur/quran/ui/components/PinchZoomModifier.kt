package com.tadabbur.quran.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.ui.theme.TadabburColors
import kotlin.math.abs

/**
 * Two-finger pinch-to-zoom gesture for smoothly scaling the Quran font size
 * without interfering with single-finger vertical scrolling, HorizontalPager page swipes,
 * or tapping individual Ayahs.
 */
fun Modifier.pinchToZoomFont(
    currentFontSizeSp: Float,
    minSp: Float = 16f,
    maxSp: Float = 44f,
    onPreviewFontSize: (Float) -> Unit,
    onCommitFontSize: (Float) -> Unit,
    onPinchActiveChanged: (Boolean) -> Unit = {}
): Modifier = composed {
    val latestFontSize by rememberUpdatedState(currentFontSizeSp)
    val latestOnPreview by rememberUpdatedState(onPreviewFontSize)
    val latestOnCommit by rememberUpdatedState(onCommitFontSize)
    val latestOnActive by rememberUpdatedState(onPinchActiveChanged)

    pointerInput(Unit) {
        awaitEachGesture {
            var isPinching = false
            var accumulatedZoom = 1f
            var liveSize = latestFontSize

            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            try {
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val pressedCount = event.changes.count { it.pressed }
                    if (pressedCount >= 2) {
                        val zoom = event.calculateZoom()
                        if (zoom != 1f) {
                            accumulatedZoom *= zoom
                            if (!isPinching && abs(1f - accumulatedZoom) > 0.03f) {
                                isPinching = true
                                liveSize = latestFontSize
                                latestOnActive(true)
                            }
                            if (isPinching) {
                                liveSize = (liveSize * zoom).coerceIn(minSp, maxSp)
                                latestOnPreview(liveSize)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } else if (isPinching) {
                        event.changes.forEach { it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            } finally {
                if (isPinching) {
                    latestOnCommit(liveSize)
                    latestOnActive(false)
                }
            }
        }
    }
}

@Composable
fun FontZoomIndicatorPill(
    visible: Boolean,
    fontSizeSp: Float,
    label: String = "حجم الخط",
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = TadabburColors.EmeraldDark.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, TadabburColors.GoldPrimary.copy(alpha = 0.7f)),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatSize,
                    contentDescription = null,
                    tint = TadabburColors.GoldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "$label: ${ArabicNormalizer.toArabicDigits(fontSizeSp.toInt())}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}
