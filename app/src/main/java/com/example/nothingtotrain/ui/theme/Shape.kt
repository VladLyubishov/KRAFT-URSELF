package com.example.nothingtotrain.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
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

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

val DefaultCutCorner = 16.dp

/** A rectangle with the top-right corner sliced off diagonally, matching the HUD-panel reference look. */
@Composable
fun cutCornerShape(cut: Dp = DefaultCutCorner): Shape {
    val cutPx = with(LocalDensity.current) { cut.toPx() }
    return remember(cutPx) {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density
            ): Outline {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width - cutPx, 0f)
                    lineTo(size.width, cutPx)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                return Outline.Generic(path)
            }
        }
    }
}
