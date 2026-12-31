package com.onehora.connect.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class OneHoraPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val panel: Color,
    val panelRaised: Color,
    val panelSoft: Color,
    val line: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentStrong: Color,
    val onAccent: Color,
    val cyan: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val glow: Color,
    val navSurface: Color,
    val navContainer: Color,
    val heroPanel: Color
)

val DarkOneHoraPalette = OneHoraPalette(
    isDark = true,
    bgTop = Color(0xFF090C0F),
    bgMid = Color(0xFF0C1013),
    bgBottom = Color(0xFF101619),
    panel = Color(0xFF141A1E),
    panelRaised = Color(0xFF1D252A),
    panelSoft = Color(0xFF11171B),
    line = Color(0xFF303A40),
    textPrimary = Color(0xFFF2F0EA),
    textSecondary = Color(0xFFB3BEC3),
    textTertiary = Color(0xFF859198),
    accent = Color(0xFFD58D67),
    accentStrong = Color(0xFFF0AE87),
    onAccent = Color(0xFF21130D),
    cyan = Color(0xFF9BBFC9),
    positive = Color(0xFF95CBAF),
    warning = Color(0xFFE1AD79),
    danger = Color(0xFFE0786D),
    glow = Color(0xFF6E3C2B),
    navSurface = Color(0xFF0A0E11),
    navContainer = Color(0xFF20292E),
    heroPanel = Color(0xFF0D1318)
)

val LightOneHoraPalette = OneHoraPalette(
    isDark = false,
    bgTop = Color(0xFFE7ECEF),
    bgMid = Color(0xFFF1F4F5),
    bgBottom = Color(0xFFE5EAED),
    panel = Color(0xFFFAFCFC),
    panelRaised = Color(0xFFE9EFF1),
    panelSoft = Color(0xFFEEF2F3),
    line = Color(0xFFC9D3D8),
    textPrimary = Color(0xFF1A2226),
    textSecondary = Color(0xFF48575E),
    textTertiary = Color(0xFF64737A),
    accent = Color(0xFFAA5938),
    accentStrong = Color(0xFF8D452B),
    onAccent = Color(0xFFFFF8F3),
    cyan = Color(0xFF476F7A),
    positive = Color(0xFF2E7256),
    warning = Color(0xFF915D2F),
    danger = Color(0xFFA44138),
    glow = Color(0xFFDCA487),
    navSurface = Color(0xFFFAFCFC),
    navContainer = Color(0xFFE4EAED),
    heroPanel = Color(0xFF0D1318)
)

val LocalOneHoraPalette = compositionLocalOf { DarkOneHoraPalette }
val LocalReduceMotion = compositionLocalOf { false }

@Composable
fun OneHoraTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (dark) DarkOneHoraPalette else LightOneHoraPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.cyan,
            background = palette.bgMid,
            surface = palette.panel,
            surfaceVariant = palette.panelRaised,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.cyan,
            background = palette.bgMid,
            surface = palette.panel,
            surfaceVariant = palette.panelRaised,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary
        )
    }

    val context = LocalContext.current
    val reduceMotion = remember(context) { isReduceMotionEnabled(context) }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(
        LocalOneHoraPalette provides palette,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun isReduceMotionEnabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)
}

private const val THEME_PREFS = "ui_preferences"
private const val KEY_THEME_MODE = "theme_mode"

fun loadThemeMode(context: Context): ThemeMode {
    val raw = context.applicationContext
        .getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
    return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }
        .getOrDefault(ThemeMode.SYSTEM)
}

fun saveThemeMode(context: Context, mode: ThemeMode) {
    context.applicationContext
        .getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_THEME_MODE, mode.name)
        .apply()
}
