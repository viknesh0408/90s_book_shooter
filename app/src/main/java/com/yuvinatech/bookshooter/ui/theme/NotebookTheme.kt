package com.yuvinatech.bookshooter.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.yuvinatech.bookshooter.R

/**
 * Clean, non-cursive print handwriting font (Patrick Hand)
 * for an authentic 90's school notebook look.
 */
val HandwritingFont: FontFamily = FontFamily(
    Font(R.font.patrick_hand, FontWeight.Normal),
    Font(R.font.patrick_hand, FontWeight.Medium),
    Font(R.font.patrick_hand, FontWeight.SemiBold),
    Font(R.font.patrick_hand, FontWeight.Bold),
    Font(R.font.patrick_hand, FontWeight.ExtraBold),
    Font(R.font.patrick_hand, FontWeight.Black)
)

object NotebookColors {
    val PaperCream = Color(0xFFFAF3E0)
    val PaperCard = Color(0xFFFFFCF2)
    val PaperShadow = Color(0xFFE6DCC2)
    val RuleLineBlue = Color(0xFFB9D6E8)
    val MarginRed = Color(0xFFE06D6D)

    val InkCharcoal = Color(0xFF1F2937)
    val InkMuted = Color(0xFF64748B)

    // Player 1: Classic Royal Blue Ballpoint
    val Player1Ink = Color(0xFF1D4ED8)
    val Player1Soft = Color(0xFFDBEAFE)

    // Player 2: Classic Green Gel Pen
    val Player2Ink = Color(0xFF15803D)
    val Player2Soft = Color(0xFFDCFCE7)

    // Red Teacher's Pen (Alerts, Eliminations, Margin)
    val RedPen = Color(0xFFDC2626)
    val RedPenSoft = Color(0xFFFEE2E2)

    // Highlighter Yellow Marker
    val HighlighterYellow = Color(0xFFFEF08A)
    val HighlighterAmber = Color(0xFFF59E0B)

    // Vintage Textbook Cover
    val BookCover = Color(0xFF7C2D12)
    val BookCoverLight = Color(0xFF9A3412)
    val BookSpine = Color(0xFF431407)
    val BookPage = Color(0xFFFFFBEB)
    val BookPageEdge = Color(0xFFE7D9B9)
}

private val NotebookColorScheme = lightColorScheme(
    primary = NotebookColors.Player1Ink,
    onPrimary = Color.White,
    secondary = NotebookColors.Player2Ink,
    onSecondary = Color.White,
    error = NotebookColors.RedPen,
    onError = Color.White,
    background = NotebookColors.PaperCream,
    onBackground = NotebookColors.InkCharcoal,
    surface = NotebookColors.PaperCard,
    onSurface = NotebookColors.InkCharcoal
)

private val NotebookTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        color = NotebookColors.InkCharcoal
    ),
    displayMedium = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        color = NotebookColors.InkCharcoal
    ),
    headlineMedium = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        color = NotebookColors.InkCharcoal
    ),
    titleMedium = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        color = NotebookColors.InkCharcoal
    ),
    bodyLarge = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        color = NotebookColors.InkCharcoal
    ),
    bodyMedium = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = NotebookColors.InkCharcoal
    ),
    bodySmall = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        color = NotebookColors.InkMuted
    ),
    labelLarge = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        color = NotebookColors.InkMuted
    ),
    labelSmall = TextStyle(
        fontFamily = HandwritingFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = NotebookColors.InkMuted
    )
)

@Composable
fun BookShooterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NotebookColorScheme,
        typography = NotebookTypography,
        content = content
    )
}
