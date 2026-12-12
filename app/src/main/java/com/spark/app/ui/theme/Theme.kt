package com.spark.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.R

/** Bundled editorial font families (Fraunces display serif + Inter UI sans). */
object SparkFont {
    val Display: FontFamily = FontFamily(
        Font(R.font.fraunces_regular, FontWeight.Normal),
        Font(R.font.fraunces_medium, FontWeight.Medium),
        Font(R.font.fraunces_semibold, FontWeight.SemiBold),
        Font(R.font.fraunces_italic, FontWeight.Normal, FontStyle.Italic),
    )

    val Sans: FontFamily = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold),
    )
}

/**
 * SPARK opens in its quiet, warm dark theme. Amber carries the main actions;
 * forest, sand, teal, and clay support reading surfaces and calm feedback.
 */
object SparkPalette {
    val Ink = Color(0xFF0E0D0C)
    val Page = Color(0xFF121110)
    val Raise1 = Color(0xFF1A1817)
    val Raise2 = Color(0xFF1E1C1B)
    val Raise3 = Color(0xFF242220)
    val Raise4 = Color(0xFF2F2C2A)

    val OnPage = Color(0xFFECE6E0)
    val OnPageDim = Color(0xFFCFC7BE)
    val Muted = Color(0xFF9E978E)
    val Outline = Color(0xFF998F86)
    val Line = Color(0xFF49433D)

    val Amber = Color(0xFFFFB454)
    val OnAmber = Color(0xFF3A2100)
    val AmberContainer = Color(0xFF5A3200)
    val OnAmberContainer = Color(0xFFFFDDB8)

    val Forest = Color(0xFF214A36)
    val ForestDeep = Color(0xFF152E22)
    val ReadingSurface = Color(0xFF211B15)

    val Sand = Color(0xFFDCC7AE)
    val SandContainer = Color(0xFF524437)

    val Teal = Color(0xFFA6D8C4)
    val TealContainer = Color(0xFF1E4F42)
    val OnTealContainer = Color(0xFFC6F3DF)

    val Clay = Color(0xFFE6A08F)
    val ClayContainer = Color(0xFF3E221D)

    val Error = Color(0xFFFFB4AB)
}

private val AmberDim = Color(0xFF8F5B00)
private val OnSand = Color(0xFF3A2E22)
private val OnSandContainer = Color(0xFFFFDDBF)
private val OnTeal = Color(0xFF00382C)
private val Variant = Color(0xFF49433C)
private val OnError = Color(0xFF690005)
private val ErrorContainer = Color(0xFF93000A)
private val OnErrorContainer = Color(0xFFFFDAD6)

private val SparkColors = darkColorScheme(
    primary = SparkPalette.Amber,
    onPrimary = SparkPalette.OnAmber,
    primaryContainer = SparkPalette.AmberContainer,
    onPrimaryContainer = SparkPalette.OnAmberContainer,
    inversePrimary = AmberDim,

    secondary = SparkPalette.Sand,
    onSecondary = OnSand,
    secondaryContainer = SparkPalette.SandContainer,
    onSecondaryContainer = OnSandContainer,

    tertiary = SparkPalette.Teal,
    onTertiary = OnTeal,
    tertiaryContainer = SparkPalette.TealContainer,
    onTertiaryContainer = SparkPalette.OnTealContainer,

    background = SparkPalette.Page,
    onBackground = SparkPalette.OnPage,
    surface = SparkPalette.Page,
    onSurface = SparkPalette.OnPage,
    surfaceVariant = Variant,
    onSurfaceVariant = SparkPalette.OnPageDim,
    surfaceTint = SparkPalette.Amber,

    surfaceContainerLowest = SparkPalette.Ink,
    surfaceContainerLow = SparkPalette.Raise1,
    surfaceContainer = SparkPalette.Raise2,
    surfaceContainerHigh = SparkPalette.Raise3,
    surfaceContainerHighest = SparkPalette.Raise4,
    surfaceDim = SparkPalette.Ink,
    surfaceBright = SparkPalette.Raise4,

    outline = SparkPalette.Outline,
    outlineVariant = SparkPalette.Line,
    inverseSurface = SparkPalette.OnPage,
    inverseOnSurface = SparkPalette.Ink,

    primaryFixed = SparkPalette.OnAmberContainer,
    primaryFixedDim = SparkPalette.Amber,
    onPrimaryFixed = SparkPalette.OnAmber,
    onPrimaryFixedVariant = SparkPalette.AmberContainer,
    secondaryFixed = OnSandContainer,
    secondaryFixedDim = SparkPalette.Sand,
    onSecondaryFixed = OnSand,
    onSecondaryFixedVariant = SparkPalette.SandContainer,
    tertiaryFixed = SparkPalette.OnTealContainer,
    tertiaryFixedDim = SparkPalette.Teal,
    onTertiaryFixed = OnTeal,
    onTertiaryFixedVariant = SparkPalette.TealContainer,

    error = SparkPalette.Error,
    onError = OnError,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    scrim = Color.Black,
)

/** Shared surface corner tokens across cards, sheets, pills, and editorial tags. */
object SparkShapes {
    val heroCard = RoundedCornerShape(24.dp)
    val card = RoundedCornerShape(20.dp)
    val slab = RoundedCornerShape(14.dp)
    val pill = CircleShape
    val notchedTag = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 3.dp,
        bottomEnd = 8.dp,
        bottomStart = 3.dp,
    )
    val sheetTop = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

/** Shared page rhythm for Home, Saved, and Me. */
object SparkSpacing {
    val pageGutter = 20.dp
    val screenTop = 8.dp
    val sectionGap = 16.dp
    val cardInset = 16.dp
    val contentGap = 8.dp
    val rowGap = 12.dp
    val labelGap = 4.dp
}

/** Shared editorial type styles used by the dashboard and library screens. */
object SparkType {
    val kicker = TextStyle(
        fontFamily = SparkFont.Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.1.sp,
    )
    val pageTitle = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-1).sp,
    )
    val homeHeadline = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1.05).sp,
    )
    val displaySmall = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    )
    val cardTitle = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.5).sp,
    )
    val quote = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Normal,
        fontSize = 18.5.sp,
        lineHeight = 24.5.sp,
        letterSpacing = (-0.2).sp,
    )
    val quoteSmall = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    )
    val body = TextStyle(
        fontFamily = SparkFont.Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
    )
    val meta = TextStyle(
        fontFamily = SparkFont.Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
    val compactMeta = TextStyle(
        fontFamily = SparkFont.Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    )
}

/** Enables tabular lining numerals so counters and timers never jitter horizontally. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

val SparkMaterialTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.2).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.1).sp,
    ),
    displaySmall = SparkType.homeHeadline,
    headlineLarge = SparkType.pageTitle,
    headlineMedium = TextStyle(
        fontFamily = SparkFont.Display,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineSmall = SparkType.cardTitle,
    titleLarge = SparkType.cardTitle,
    titleMedium = TextStyle(
        fontFamily = SparkFont.Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = SparkFont.Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = SparkType.body,
    bodyMedium = TextStyle(
        fontFamily = SparkFont.Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = SparkType.meta,
    labelLarge = TextStyle(
        fontFamily = SparkFont.Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = SparkType.meta,
    labelSmall = SparkType.compactMeta,
)

@Composable
fun SparkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SparkColors,
        typography = SparkMaterialTypography,
        content = content,
    )
}
