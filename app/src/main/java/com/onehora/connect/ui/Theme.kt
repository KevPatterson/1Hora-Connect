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
    bgTop = Color(0xFF111719),
    bgMid = Color(0xFF111719),
    bgBottom = Color(0xFF151D1F),
    panel = Color(0xFF192225),
    panelRaised = Color(0xFF222D30),
    panelSoft = Color(0xFF161F21),
    line = Color(0xFF354144),
    textPrimary = Color(0xFFE9E7DF),
    textSecondary = Color(0xFFAEB9B4),
    textTertiary = Color(0xFF8C9993),
    accent = Color(0xFF9BCDBB),
    accentStrong = Color(0xFFB8DECF),
    onAccent = Color(0xFF111719),
    cyan = Color(0xFF9BCDBB),
    positive = Color(0xFF9BCDBB),
    warning = Color(0xFFC98770),
    danger = Color(0xFFD7786A),
    glow = Color(0xFF315E51),
    navSurface = Color(0xFF111719),
    navContainer = Color(0xFF192225),
    heroPanel = Color(0xFF1E2B2B)
)

val LightOneHoraPalette = OneHoraPalette(
    isDark = false,
    bgTop = Color(0xFFE7E8E1),
    bgMid = Color(0xFFE7E8E1),
    bgBottom = Color(0xFFDDE2DC),
    panel = Color(0xFFF3F3ED),
    panelRaised = Color(0xFFE2E6DF),
    panelSoft = Color(0xFFEEF0EA),
    line = Color(0xFFC4CEC7),
    textPrimary = Color(0xFF1B2526),
    textSecondary = Color(0xFF46544E),
    textTertiary = Color(0xFF66736E),
    accent = Color(0xFF315E51),
    accentStrong = Color(0xFF274C41),
    onAccent = Color(0xFFF3F3ED),
    cyan = Color(0xFF315E51),
    positive = Color(0xFF276B52),
    warning = Color(0xFF87513D),
    danger = Color(0xFFA23F36),
    glow = Color(0xFF9BCDBB),
    navSurface = Color(0xFFF3F3ED),
    navContainer = Color(0xFFE2E6DF),
    heroPanel = Color(0xFFDDE5DD)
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
