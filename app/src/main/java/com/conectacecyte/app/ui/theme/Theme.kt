package com.conectacecyte.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import com.conectacecyte.app.data.AppSettings
import com.conectacecyte.app.data.ThemeMode

data class SeedColor(val name: String, val argb: Long)

/** Colores semilla para las paletas manuales (la primera es la predeterminada). */
val SeedColors = listOf(
    SeedColor("Azul institucional", 0xFF2A5CAA),
    SeedColor("Índigo", 0xFF4F5BD5),
    SeedColor("Violeta", 0xFF7C5CD6),
    SeedColor("Turquesa", 0xFF00838F),
    SeedColor("Verde", 0xFF2E7D32),
    SeedColor("Lima", 0xFF7A8B00),
    SeedColor("Ámbar", 0xFFC77800),
    SeedColor("Naranja", 0xFFE0541B),
    SeedColor("Rojo", 0xFFC62828),
    SeedColor("Rosa", 0xFFC2185B)
)

private val base = Typography()
private val AppTypography = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ConectaTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colorScheme = if (settings.useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // Material You: colores tomados del fondo de pantalla
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        SeedPalette.scheme(Color(settings.seedColor), dark)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(colorScheme = colorScheme, typography = AppTypography, shapes = AppShapes) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            content()
        }
    }
}

/**
 * Genera un ColorScheme de Material 3 a partir de un color semilla (tonos en HSL, sin dependencias
 * extra). En Android 12+ se puede usar el esquema dinámico del sistema (ver ConectaTheme).
 */
object SeedPalette {

    private fun c(h: Float, s: Float, l: Float): Color =
        Color(ColorUtils.HSLToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

    fun scheme(seed: Color, dark: Boolean): ColorScheme {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(seed.toArgb(), hsl)
        val h = hsl[0]
        val s = hsl[1].coerceIn(0.35f, 0.75f)
        val h3 = h + 60f

        return if (dark) {
            darkColorScheme(
                primary = c(h, s, 0.80f),
                onPrimary = c(h, s, 0.20f),
                primaryContainer = c(h, s, 0.30f),
                onPrimaryContainer = c(h, s, 0.90f),
                secondary = c(h, s * 0.35f, 0.80f),
                onSecondary = c(h, s * 0.35f, 0.20f),
                secondaryContainer = c(h, s * 0.30f, 0.30f),
                onSecondaryContainer = c(h, s * 0.30f, 0.90f),
                tertiary = c(h3, s * 0.5f, 0.80f),
                onTertiary = c(h3, s * 0.5f, 0.20f),
                tertiaryContainer = c(h3, s * 0.4f, 0.30f),
                onTertiaryContainer = c(h3, s * 0.4f, 0.90f),
                background = c(h, 0.12f, 0.07f),
                onBackground = c(h, 0.10f, 0.90f),
                surface = c(h, 0.12f, 0.07f),
                onSurface = c(h, 0.10f, 0.90f),
                surfaceVariant = c(h, 0.10f, 0.22f),
                onSurfaceVariant = c(h, 0.14f, 0.78f),
                surfaceContainerLowest = c(h, 0.12f, 0.05f),
                surfaceContainerLow = c(h, 0.12f, 0.10f),
                surfaceContainer = c(h, 0.12f, 0.13f),
                surfaceContainerHigh = c(h, 0.12f, 0.17f),
                surfaceContainerHighest = c(h, 0.12f, 0.21f),
                outline = c(h, 0.08f, 0.58f),
                outlineVariant = c(h, 0.10f, 0.30f)
            )
        } else {
            lightColorScheme(
                primary = c(h, s, 0.40f),
                onPrimary = Color.White,
                primaryContainer = c(h, s, 0.90f),
                onPrimaryContainer = c(h, s, 0.12f),
                secondary = c(h, s * 0.35f, 0.40f),
                onSecondary = Color.White,
                secondaryContainer = c(h, s * 0.30f, 0.90f),
                onSecondaryContainer = c(h, s * 0.30f, 0.12f),
                tertiary = c(h3, s * 0.5f, 0.40f),
                onTertiary = Color.White,
                tertiaryContainer = c(h3, s * 0.4f, 0.90f),
                onTertiaryContainer = c(h3, s * 0.4f, 0.12f),
                background = c(h, 0.40f, 0.98f),
                onBackground = c(h, 0.10f, 0.10f),
                surface = c(h, 0.40f, 0.98f),
                onSurface = c(h, 0.10f, 0.10f),
                surfaceVariant = c(h, 0.25f, 0.90f),
                onSurfaceVariant = c(h, 0.12f, 0.30f),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = c(h, 0.35f, 0.96f),
                surfaceContainer = c(h, 0.30f, 0.94f),
                surfaceContainerHigh = c(h, 0.28f, 0.92f),
                surfaceContainerHighest = c(h, 0.26f, 0.90f),
                outline = c(h, 0.08f, 0.46f),
                outlineVariant = c(h, 0.15f, 0.80f)
            )
        }
    }
}
