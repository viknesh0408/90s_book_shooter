package com.yuvinatech.bookshooter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yuvinatech.bookshooter.ui.theme.NotebookColors

/**
 * Full-screen nostalgic 90's ruled school notebook background
 * with cyan horizontal lines, red vertical margin line, and binder punch holes.
 */
@Composable
fun NotebookPaperBackground(
    modifier: Modifier = Modifier,
    showMarginLine: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NotebookColors.PaperCream)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineSpacing = 28.dp.toPx()
            val topHeaderOffset = 44.dp.toPx()

            // Horizontal ruled cyan lines
            var y = topHeaderOffset
            while (y < size.height) {
                drawLine(
                    color = NotebookColors.RuleLineBlue.copy(alpha = 0.72f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += lineSpacing
            }

            if (showMarginLine) {
                // Classic double red margin line on the left
                val marginX = 28.dp.toPx()
                drawLine(
                    color = NotebookColors.MarginRed.copy(alpha = 0.65f),
                    start = Offset(marginX, 0f),
                    end = Offset(marginX, size.height),
                    strokeWidth = 1.3.dp.toPx()
                )
                drawLine(
                    color = NotebookColors.MarginRed.copy(alpha = 0.3f),
                    start = Offset(marginX + 3.dp.toPx(), 0f),
                    end = Offset(marginX + 3.dp.toPx(), size.height),
                    strokeWidth = 0.8.dp.toPx()
                )

                // Subtle binder punch holes in left margin
                val holeX = 13.dp.toPx()
                var holeY = 64.dp.toPx()
                val holeSpacing = 110.dp.toPx()
                while (holeY < size.height - 40.dp.toPx()) {
                    drawCircle(
                        color = NotebookColors.PaperShadow.copy(alpha = 0.85f),
                        radius = 5.5.dp.toPx(),
                        center = Offset(holeX, holeY)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = 4.2.dp.toPx(),
                        center = Offset(holeX + 0.8.dp.toPx(), holeY + 0.8.dp.toPx())
                    )
                    holeY += holeSpacing
                }
            }
        }
        content()
    }
}
