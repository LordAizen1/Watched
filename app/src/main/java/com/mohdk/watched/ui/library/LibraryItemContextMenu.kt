package com.mohdk.watched.ui.library

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.mohdk.watched.domain.model.Status
import com.mohdk.watched.domain.model.UserMovie
import com.mohdk.watched.ui.components.MoviePoster
import kotlin.math.roundToInt

/**
 * iOS-style hold menu. The grid behind is blurred (by the caller), this draws a dim scrim, the
 * pressed poster lifted at its captured [bounds], and an action menu just above or below it.
 */
@Composable
fun LibraryItemContextMenu(
    item: UserMovie,
    bounds: Rect,
    onMove: (Status) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Fill the whole window so window-space bounds line up with our offsets.
    val atOrigin = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset = IntOffset.Zero
        }
    }

    Popup(
        popupPositionProvider = atOrigin,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        val density = LocalDensity.current
        val scale = remember { Animatable(0.92f) }
        LaunchedEffect(Unit) {
            scale.animateTo(1.06f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .background(Color.Black.copy(alpha = 0.55f)),
        ) {
            val gapPx = with(density) { 10.dp.toPx() }
            val windowHeightPx = constraints.maxHeight
            val posterW = with(density) { bounds.width.toDp() }
            val posterH = with(density) { bounds.height.toDp() }

            var menuHeight by remember { mutableIntStateOf(0) }
            val menuWidthDp = posterW.coerceAtLeast(200.dp)
            val menuWidthPx = with(density) { menuWidthDp.toPx() }
            val marginPx = with(density) { 12.dp.toPx() }
            val topSafePx = with(density) { 48.dp.toPx() }
            val bottomSafePx = with(density) { 120.dp.toPx() }
            val windowW = constraints.maxWidth.toFloat()
            val windowH = windowHeightPx.toFloat()
            val safeTop = topSafePx
            val safeBottom = windowH - bottomSafePx

            // Lift the poster from where it sits, but if the card was partly under the nav bar (or
            // up under the header) pull the whole preview back into the safe area so it never draws
            // over the bars.
            val posterHeightPx = bounds.height
            val posterMaxTop = (safeBottom - posterHeightPx).coerceAtLeast(safeTop)
            val posterTop = bounds.top.coerceIn(safeTop, posterMaxTop)
            val posterBottom = posterTop + posterHeightPx
            val posterMaxLeft = (windowW - bounds.width - marginPx).coerceAtLeast(marginPx)
            val posterLeft = bounds.left.coerceIn(marginPx, posterMaxLeft)

            // The lifted poster, scaled up.
            Box(
                modifier = Modifier
                    .offset { IntOffset(posterLeft.roundToInt(), posterTop.roundToInt()) }
                    .size(posterW, posterH)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .clip(RoundedCornerShape(10.dp)),
            ) {
                MoviePoster(
                    posterPath = item.movie.posterPath,
                    title = item.movie.title,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Place the menu next to the lifted poster, keeping it clear of the top area and the
            // bottom nav bar.
            val belowY = posterBottom + gapPx
            val aboveY = posterTop - gapPx - menuHeight
            val fitsBelow = belowY + menuHeight <= safeBottom
            val maxY = (safeBottom - menuHeight).coerceAtLeast(safeTop)
            val menuY = (if (fitsBelow) belowY else aboveY).coerceIn(safeTop, maxY)
            // Center the menu under the poster so left and right cards look the same. The menu is
            // a bit wider than the poster, so left-aligning it made left cards look lopsided.
            val posterCenterX = posterLeft + bounds.width / 2f
            val maxX = (windowW - menuWidthPx - marginPx).coerceAtLeast(marginPx)
            val menuX = (posterCenterX - menuWidthPx / 2f).coerceIn(marginPx, maxX)

            val target = if (item.status == Status.WATCHED) Status.WATCHLIST else Status.WATCHED
            val moveLabel = if (target == Status.WATCHLIST) "Move to Watchlist" else "Mark as watched"
            val moveIcon = if (target == Status.WATCHLIST) Icons.Filled.Bookmark else Icons.Filled.CheckCircle

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .offset { IntOffset(menuX.roundToInt(), menuY.roundToInt()) }
                    .width(menuWidthDp)
                    .onGloballyPositioned { menuHeight = it.size.height },
            ) {
                androidx.compose.foundation.layout.Column {
                    MenuRow(
                        label = moveLabel,
                        icon = moveIcon,
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { onMove(target) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    MenuRow(
                        label = "Remove",
                        icon = Icons.Outlined.DeleteOutline,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onRemove,
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint,
            modifier = Modifier.weight(1f),
        )
        Icon(imageVector = icon, contentDescription = null, tint = tint)
    }
}
