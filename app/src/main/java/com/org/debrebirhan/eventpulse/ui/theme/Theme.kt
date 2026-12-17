package com.org.debrebirhan.eventpulse.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.org.debrebirhan.eventpulse.R
import com.org.debrebirhan.eventpulse.data.ThemeMode

val provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

val poppinsFont = GoogleFont("Poppins")

val PoppinsFontFamily = FontFamily(
    Font(googleFont = poppinsFont, fontProvider = provider, weight = FontWeight.Light),
    Font(googleFont = poppinsFont, fontProvider = provider, weight = FontWeight.Normal),
    Font(googleFont = poppinsFont, fontProvider = provider, weight = FontWeight.Medium),
    Font(googleFont = poppinsFont, fontProvider = provider, weight = FontWeight.SemiBold),
    Font(googleFont = poppinsFont, fontProvider = provider, weight = FontWeight.Bold)
)

val EventPulseTypography = Typography(
    // Display 28sp
    displayLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp
    ),
    displayMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp
    ),
    displaySmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp
    ),
    // Title 20sp
    headlineLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp
    ),
    // Subtitle 16sp
    titleLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp
    ),
    // Body 14sp
    bodyLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp
    ),
    // Caption / Label (min 12sp)
    labelLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    )
)

private val LightColorScheme = lightColorScheme(
    primary = OrangeAccent,
    onPrimary = OnAccentLight,
    primaryContainer = NavyStructure,
    onPrimaryContainer = IvoryLight,
    secondary = NavyStructure,
    onSecondary = SurfaceCardLight,
    secondaryContainer = Color(0x141E2A44),
    onSecondaryContainer = NavyStructure,
    tertiary = OrangeAccent,
    onTertiary = OnAccentLight,
    tertiaryContainer = Color(0x1AB84700),
    onTertiaryContainer = OrangeAccent,
    background = IvoryLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceCardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = IvoryLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceTint = Color.Transparent,
    inverseSurface = TextPrimaryLight,
    inverseOnSurface = IvoryLight,
    inversePrimary = LightOrangeAccent,
    error = StatusErrorLight,
    onError = Color.White,
    errorContainer = Color(0x1AB3261E),
    onErrorContainer = StatusErrorLight,
    outline = BorderLight,
    outlineVariant = DividerLight,
    scrim = Color(0x80000000),
    surfaceContainerHighest = SurfaceCardLight,
    surfaceContainerHigh = SurfaceCardLight,
    surfaceContainer = SurfaceCardLight,
    surfaceContainerLow = SurfaceCardLight,
    surfaceContainerLowest = SurfaceCardLight
)

private val DarkColorScheme = darkColorScheme(
    primary = LightOrangeAccent,
    onPrimary = OnAccentDark,
    primaryContainer = NavyStructure,
    onPrimaryContainer = TextPrimaryDark,
    secondary = NavyStructure,
    onSecondary = TextPrimaryDark,
    secondaryContainer = Color(0x331E2A44),
    onSecondaryContainer = TextPrimaryDark,
    tertiary = LightOrangeAccent,
    onTertiary = OnAccentDark,
    tertiaryContainer = Color(0x26FF9A52),
    onTertiaryContainer = LightOrangeAccent,
    background = InkDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceCardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = InkDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceTint = Color.Transparent,
    inverseSurface = TextPrimaryDark,
    inverseOnSurface = InkDark,
    inversePrimary = OrangeAccent,
    error = StatusErrorDark,
    onError = InkDark,
    errorContainer = Color(0x33FFB4AB),
    onErrorContainer = StatusErrorDark,
    outline = BorderDark,
    outlineVariant = DividerDark,
    scrim = Color(0x80000000),
    surfaceContainerHighest = SurfaceCardDark,
    surfaceContainerHigh = SurfaceCardDark,
    surfaceContainer = SurfaceCardDark,
    surfaceContainerLow = SurfaceCardDark,
    surfaceContainerLowest = SurfaceCardDark
)

@Composable
fun EventPulseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColorHex: String = "B84700",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val primaryAccent = remember(accentColorHex) {
        try {
            Color(android.graphics.Color.parseColor("#$accentColorHex"))
        } catch (e: Exception) {
            OrangeAccent
        }
    }
    val lightAccent = remember(primaryAccent) {
        primaryAccent.copy(alpha = 0.85f)
    }

    val colorScheme = if (darkTheme) {
        DarkColorScheme.copy(
            primary = lightAccent,
            tertiary = lightAccent,
            inversePrimary = primaryAccent
        )
    } else {
        LightColorScheme.copy(
            primary = primaryAccent,
            tertiary = primaryAccent,
            inversePrimary = lightAccent
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EventPulseTypography,
        content = content
    )
}

@Composable
fun HahuEventsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColorHex: String = "B84700",
    content: @Composable () -> Unit
) {
    EventPulseTheme(
        themeMode = themeMode,
        accentColorHex = accentColorHex,
        content = content
    )
}
