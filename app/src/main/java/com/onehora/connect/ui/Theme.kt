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
    bgTop = Color(0xFF0C1425),
    bgMid = Color(0xFF070B14),
    bgBottom = Color(0xFF090F1D),
    panel = Color(0xFF111A2B),
    panelRaised = Color(0xFF17243A),
    panelSoft = Color(0xFF0F1727),
    line = Color(0xFF26344D),
    textPrimary = Color(0xFFF4F7FF),
    textSecondary = Color(0xFFA3B0C6),
    textTertiary = Color(0xFF8796AF),
    accent = Color(0xFF83A7FF),
    accentStrong = Color(0xFFA9C2FF),
    onAccent = Color(0xFF070B14),
    cyan = Color(0xFF76E3E0),
    positive = Color(0xFF73D6A2),
    warning = Color(0xFFF1C47A),
    danger = Color(0xFFFF9B9B),
    glow = Color(0xFF3E78E8),
    navSurface = Color(0xFF0B1220),
    navContainer = Color(0xFF151F31),
    heroPanel = Color(0xFF111D32)
)

val LightOneHoraPalette = OneHoraPalette(
    isDark = false,
    bgTop = Color(0xFFF8FAFF),
    bgMid = Color(0xFFEEF3FB),
    bgBottom = Color(0xFFE7EDF9),
    panel = Color(0xFFFFFFFF),
    panelRaised = Color(0xFFE9EFF9),
    panelSoft = Color(0xFFF4F7FD),
    line = Color(0xFFD3DDEC),
    textPrimary = Color(0xFF101828),
    textSecondary = Color(0xFF46556D),
    textTertiary = Color(0xFF5E6C83),
    accent = Color(0xFF2D5BD7),
    accentStrong = Color(0xFF1D43AE),
    onAccent = Color(0xFFFFFFFF),
    cyan = Color(0xFF0A7F86),
    positive = Color(0xFF147A58),
    warning = Color(0xFF925408),
    danger = Color(0xFFB42318),
    glow = Color(0xFF6D97F0),
    navSurface = Color(0xFFFFFFFF),
    navContainer = Color(0xFFE7EDF8),
    heroPanel = Color(0xFFE1EAFF)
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
