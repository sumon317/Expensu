package com.expensu.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Semantic status colors accessible throughout the UI. */
data class SemanticColors(
    val expense: Color,
    val income: Color,
    val split: Color,
    val warning: Color,
    val isDark: Boolean
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        expense = Color(0xFFC23B32),
        income = Color(0xFF1F7A3E),
        split = Color(0xFF4758B8),
        warning = Color(0xFFC47A1C),
        isDark = false
    )
}

@Composable
fun expenseColor(): Color = LocalSemanticColors.current.expense

@Composable
fun incomeColor(): Color = LocalSemanticColors.current.income

@Composable
fun splitColor(): Color = LocalSemanticColors.current.split

@Composable
fun warningColor(): Color = LocalSemanticColors.current.warning

@Composable
fun isExpensuDark(): Boolean = LocalSemanticColors.current.isDark

@Composable
fun ExpensuTheme(
    palette: AppThemePalette = AppThemePalette.FOREST_LINEN,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = if (palette == AppThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        staticColorSchemeFor(palette, darkTheme)
    }

    val semantics = if (darkTheme) {
        SemanticColors(
            expense = Color(0xFFFF8E85),
            income = Color(0xFF7BE39A),
            split = Color(0xFFA7B8FF),
            warning = Color(0xFFF6C26B),
            isDark = true
        )
    } else {
        SemanticColors(
            expense = Color(0xFFC23B32),
            income = Color(0xFF1F7A3E),
            split = Color(0xFF3E4FA8),
            warning = Color(0xFFB86C10),
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides semantics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ExpensuTypography,
            shapes = ExpensuShapes,
            content = content
        )
    }
}
