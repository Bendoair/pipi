package pipi.android.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Wide row silhouette: flat rectangle in the middle, half-diamond tips on each side.
 * Top and bottom stay straight; only the ends are cut.
 */
fun flatClamShellShape(sideTipWidth: Float): Shape = FlatClamShellShape(sideTipWidth)

@Composable
fun flatClamShellShape(sideTipWidth: Dp = 12.dp): Shape {
    val tipPx = with(LocalDensity.current) { sideTipWidth.toPx() }
    return remember(tipPx) { FlatClamShellShape(tipPx) }
}

private class FlatClamShellShape(
    private val sideTipWidth: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val tip = sideTipWidth.coerceIn(0f, size.width / 2f)
        val path = Path().apply {
            // Flat top of the middle rect
            moveTo(tip, 0f)
            lineTo(size.width - tip, 0f)
            // Right half-diamond tip
            lineTo(size.width, size.height / 2f)
            // Flat bottom of the middle rect
            lineTo(size.width - tip, size.height)
            lineTo(tip, size.height)
            // Left half-diamond tip
            lineTo(0f, size.height / 2f)
            close()
        }
        return Outline.Generic(path)
    }
}
