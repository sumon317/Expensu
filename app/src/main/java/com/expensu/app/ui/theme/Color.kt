package com.expensu.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Original Material 3 Expressive color palettes for Expensu.
 * Warm, tactile paper-and-botanical surfaces inspired by editorial finance
 * minimalism without copying external color tokens verbatim.
 */
enum class AppThemePalette(
    val id: String,
    val label: String,
    val subtitle: String,
    val previewSwatch: Color,
    val previewAccent: Color
) {
    FOREST_LINEN(
        id = "forest_linen",
        label = "Forest Linen",
        subtitle = "Warm paper & botanical green",
        previewSwatch = Color(0xFF2B6232),
        previewAccent = Color(0xFFCBE7C2)
    ),
    CLAY_APRICOT(
        id = "clay_apricot",
        label = "Terracotta Sun",
        subtitle = "Warm clay & sunlit apricot",
        previewSwatch = Color(0xFFA94324),
        previewAccent = Color(0xFFFCDCD1)
    ),
    NORDIC_COBALT(
        id = "nordic_cobalt",
        label = "Nordic Slate",
        subtitle = "Cool mist & fjord cobalt",
        previewSwatch = Color(0xFF235699),
        previewAccent = Color(0xFFD4E4FA)
    ),
    PLUM_EDITORIAL(
        id = "plum_editorial",
        label = "Plum Editorial",
        subtitle = "Soft pearl & rich amethyst",
        previewSwatch = Color(0xFF6B398C),
        previewAccent = Color(0xFFECDDFB)
    ),
    MIDNIGHT_OBSIDIAN(
        id = "midnight_obsidian",
        label = "Midnight AMOLED",
        subtitle = "Pure black & crisp mint",
        previewSwatch = Color(0xFF0A0C0A),
        previewAccent = Color(0xFF6CE491)
    ),
    DYNAMIC(
        id = "dynamic",
        label = "Material You",
        subtitle = "Matches your wallpaper (Android 12+)",
        previewSwatch = Color(0xFF4F6652),
        previewAccent = Color(0xFFDCE8D8)
    );

    companion object {
        fun fromId(id: String?): AppThemePalette =
            entries.firstOrNull { it.id == id } ?: FOREST_LINEN
    }
}

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

// ---- Forest Linen (Default) ----
private val ForestLinenLight = lightColorScheme(
    primary = Color(0xFF2B6232),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBE7C2),
    onPrimaryContainer = Color(0xFF0E2C12),
    secondary = Color(0xFF6E5B23),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5E5B8),
    onSecondaryContainer = Color(0xFF261D03),
    tertiary = Color(0xFF2E6668),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC4ECEE),
    onTertiaryContainer = Color(0xFF06292B),
    background = Color(0xFFF7F6EE),
    onBackground = Color(0xFF191D17),
    surface = Color(0xFFF7F6EE),
    onSurface = Color(0xFF191D17),
    surfaceVariant = Color(0xFFE4E4D7),
    onSurfaceVariant = Color(0xFF454A40),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F1E7),
    surfaceContainer = Color(0xFFECEBE0),
    surfaceContainerHigh = Color(0xFFE5E4D8),
    surfaceContainerHighest = Color(0xFFDDDCD0),
    outline = Color(0xFF767B70),
    outlineVariant = Color(0xFFC7C9BC),
    error = Color(0xFFBA2D2D),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val ForestLinenDark = darkColorScheme(
    primary = Color(0xFF96D69B),
    onPrimary = Color(0xFF0A3813),
    primaryContainer = Color(0xFF1E4E25),
    onPrimaryContainer = Color(0xFFCBE7C2),
    secondary = Color(0xFFDCC98E),
    onSecondary = Color(0xFF3C2F06),
    secondaryContainer = Color(0xFF554516),
    onSecondaryContainer = Color(0xFFF5E5B8),
    tertiary = Color(0xFF93D1D4),
    onTertiary = Color(0xFF053739),
    tertiaryContainer = Color(0xFF1A4E50),
    onTertiaryContainer = Color(0xFFC4ECEE),
    background = Color(0xFF121511),
    onBackground = Color(0xFFE3E5DC),
    surface = Color(0xFF121511),
    onSurface = Color(0xFFE3E5DC),
    surfaceVariant = Color(0xFF42483E),
    onSurfaceVariant = Color(0xFFC2C8BC),
    surfaceContainerLowest = Color(0xFF0D100C),
    surfaceContainerLow = Color(0xFF191D17),
    surfaceContainer = Color(0xFF1E221C),
    surfaceContainerHigh = Color(0xFF282D25),
    surfaceContainerHighest = Color(0xFF33382F),
    outline = Color(0xFF8C9286),
    outlineVariant = Color(0xFF42483E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// ---- Terracotta Sun ----
private val ClayApricotLight = lightColorScheme(
    primary = Color(0xFFA94324),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFCDCD1),
    onPrimaryContainer = Color(0xFF3C1004),
    secondary = Color(0xFF855A1E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE1BA),
    onSecondaryContainer = Color(0xFF2B1A02),
    tertiary = Color(0xFF44684B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC8E9CD),
    onTertiaryContainer = Color(0xFF08220E),
    background = Color(0xFFFAF5F0),
    onBackground = Color(0xFF211A17),
    surface = Color(0xFFFAF5F0),
    onSurface = Color(0xFF211A17),
    surfaceVariant = Color(0xFFEDE0D8),
    onSurfaceVariant = Color(0xFF53453E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6EFEA),
    surfaceContainer = Color(0xFFEFE7E0),
    surfaceContainerHigh = Color(0xFFE9E0D8),
    surfaceContainerHighest = Color(0xFFE2D8CE),
    outline = Color(0xFF84746B),
    outlineVariant = Color(0xFFD5C4BA),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val ClayApricotDark = darkColorScheme(
    primary = Color(0xFFFFB59D),
    onPrimary = Color(0xFF5F1C08),
    primaryContainer = Color(0xFF842E14),
    onPrimaryContainer = Color(0xFFFCDCD1),
    secondary = Color(0xFFECC185),
    onSecondary = Color(0xFF482C04),
    secondaryContainer = Color(0xFF664210),
    onSecondaryContainer = Color(0xFFFBE1BA),
    tertiary = Color(0xFFA5CEA9),
    onTertiary = Color(0xFF14381C),
    tertiaryContainer = Color(0xFF2B5032),
    onTertiaryContainer = Color(0xFFC8E9CD),
    background = Color(0xFF191311),
    onBackground = Color(0xFFEDE0DA),
    surface = Color(0xFF191311),
    onSurface = Color(0xFFEDE0DA),
    surfaceVariant = Color(0xFF50433D),
    onSurfaceVariant = Color(0xFFD4C3BA),
    surfaceContainerLowest = Color(0xFF130E0C),
    surfaceContainerLow = Color(0xFF211A17),
    surfaceContainer = Color(0xFF261F1B),
    surfaceContainerHigh = Color(0xFF312925),
    surfaceContainerHighest = Color(0xFF3C332E),
    outline = Color(0xFF9C8D85),
    outlineVariant = Color(0xFF50433D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// ---- Nordic Slate ----
private val NordicCobaltLight = lightColorScheme(
    primary = Color(0xFF235699),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4E4FA),
    onPrimaryContainer = Color(0xFF071D3C),
    secondary = Color(0xFF1F6A78),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC3ECEF),
    onSecondaryContainer = Color(0xFF032329),
    tertiary = Color(0xFF5A568C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE2DFFF),
    onTertiaryContainer = Color(0xFF181442),
    background = Color(0xFFF4F7FA),
    onBackground = Color(0xFF181C21),
    surface = Color(0xFFF4F7FA),
    onSurface = Color(0xFF181C21),
    surfaceVariant = Color(0xFFE0E5EC),
    onSurfaceVariant = Color(0xFF434952),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF2F7),
    surfaceContainer = Color(0xFFE7ECF2),
    surfaceContainerHigh = Color(0xFFE0E6EE),
    surfaceContainerHighest = Color(0xFFD9E0E8),
    outline = Color(0xFF737983),
    outlineVariant = Color(0xFFC3C9D4),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val NordicCobaltDark = darkColorScheme(
    primary = Color(0xFFA6C8FF),
    onPrimary = Color(0xFF0B2F60),
    primaryContainer = Color(0xFF15427E),
    onPrimaryContainer = Color(0xFFD4E4FA),
    secondary = Color(0xFF95D3DE),
    onSecondary = Color(0xFF04363F),
    secondaryContainer = Color(0xFF124F5A),
    onSecondaryContainer = Color(0xFFC3ECEF),
    tertiary = Color(0xFFC4C0FC),
    onTertiary = Color(0xFF2B285A),
    tertiaryContainer = Color(0xFF423E72),
    onTertiaryContainer = Color(0xFFE2DFFF),
    background = Color(0xFF111419),
    onBackground = Color(0xFFE2E5EC),
    surface = Color(0xFF111419),
    onSurface = Color(0xFFE2E5EC),
    surfaceVariant = Color(0xFF424751),
    onSurfaceVariant = Color(0xFFC2C7D2),
    surfaceContainerLowest = Color(0xFF0B0E12),
    surfaceContainerLow = Color(0xFF181C21),
    surfaceContainer = Color(0xFF1D2127),
    surfaceContainerHigh = Color(0xFF272C33),
    surfaceContainerHighest = Color(0xFF32373E),
    outline = Color(0xFF8C929D),
    outlineVariant = Color(0xFF424751),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// ---- Plum Editorial ----
private val PlumEditorialLight = lightColorScheme(
    primary = Color(0xFF6B398C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFECDDFB),
    onPrimaryContainer = Color(0xFF26093E),
    secondary = Color(0xFF8C4166),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBDCE9),
    onSecondaryContainer = Color(0xFF390A22),
    tertiary = Color(0xFF3C6A5B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC4ECDF),
    onTertiaryContainer = Color(0xFF04251C),
    background = Color(0xFFF9F5FA),
    onBackground = Color(0xFF1E1A21),
    surface = Color(0xFFF9F5FA),
    onSurface = Color(0xFF1E1A21),
    surfaceVariant = Color(0xFFEAE2EE),
    onSurfaceVariant = Color(0xFF4B4450),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4EFF6),
    surfaceContainer = Color(0xFFEEE8F1),
    surfaceContainerHigh = Color(0xFFE8E1EC),
    surfaceContainerHighest = Color(0xFFE1DAE6),
    outline = Color(0xFF7B7380),
    outlineVariant = Color(0xFFCCC3D1),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val PlumEditorialDark = darkColorScheme(
    primary = Color(0xFFD6B9F8),
    onPrimary = Color(0xFF3E135C),
    primaryContainer = Color(0xFF542574),
    onPrimaryContainer = Color(0xFFECDDFB),
    secondary = Color(0xFFF2B5D3),
    onSecondary = Color(0xFF541637),
    secondaryContainer = Color(0xFF702B4F),
    onSecondaryContainer = Color(0xFFFBDCE9),
    tertiary = Color(0xFFA0D2C2),
    onTertiary = Color(0xFF0D3A2D),
    tertiaryContainer = Color(0xFF245144),
    onTertiaryContainer = Color(0xFFC4ECDF),
    background = Color(0xFF151218),
    onBackground = Color(0xFFE8E0EB),
    surface = Color(0xFF151218),
    onSurface = Color(0xFFE8E0EB),
    surfaceVariant = Color(0xFF4A434F),
    onSurfaceVariant = Color(0xFFCBC2D0),
    surfaceContainerLowest = Color(0xFF0F0D12),
    surfaceContainerLow = Color(0xFF1E1A21),
    surfaceContainer = Color(0xFF231E26),
    surfaceContainerHigh = Color(0xFF2D2831),
    surfaceContainerHighest = Color(0xFF38323D),
    outline = Color(0xFF948C99),
    outlineVariant = Color(0xFF4A434F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// ---- Midnight AMOLED ----
private val MidnightAmoledDark = darkColorScheme(
    primary = Color(0xFF6CE491),
    onPrimary = Color(0xFF003919),
    primaryContainer = Color(0xFF163A22),
    onPrimaryContainer = Color(0xFFB7F6C4),
    secondary = Color(0xFFE6C876),
    onSecondary = Color(0xFF3C2E00),
    secondaryContainer = Color(0xFF2D2712),
    onSecondaryContainer = Color(0xFFFFE59E),
    tertiary = Color(0xFF82D6E3),
    onTertiary = Color(0xFF00363E),
    tertiaryContainer = Color(0xFF122E34),
    onTertiaryContainer = Color(0xFFB9F2FB),
    background = Color(0xFF000000),
    onBackground = Color(0xFFEAEEEA),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFEAEEEA),
    surfaceVariant = Color(0xFF202521),
    onSurfaceVariant = Color(0xFFB3BCB4),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0C0E0C),
    surfaceContainer = Color(0xFF121613),
    surfaceContainerHigh = Color(0xFF1A201B),
    surfaceContainerHighest = Color(0xFF232B24),
    outline = Color(0xFF566057),
    outlineVariant = Color(0xFF252D26),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF5C0005),
    errorContainer = Color(0xFF491214),
    onErrorContainer = Color(0xFFFFDAD6)
)

fun staticColorSchemeFor(palette: AppThemePalette, darkTheme: Boolean): ColorScheme = when (palette) {
    AppThemePalette.FOREST_LINEN -> if (darkTheme) ForestLinenDark else ForestLinenLight
    AppThemePalette.CLAY_APRICOT -> if (darkTheme) ClayApricotDark else ClayApricotLight
    AppThemePalette.NORDIC_COBALT -> if (darkTheme) NordicCobaltDark else NordicCobaltLight
    AppThemePalette.PLUM_EDITORIAL -> if (darkTheme) PlumEditorialDark else PlumEditorialLight
    AppThemePalette.MIDNIGHT_OBSIDIAN -> if (darkTheme) MidnightAmoledDark else ForestLinenLight
    AppThemePalette.DYNAMIC -> if (darkTheme) ForestLinenDark else ForestLinenLight
}

/** 12 soft group card tints inspired by Caravella's pastel/deep group styling. */
data class GroupTint(val id: Int, val label: String, val light: Color, val dark: Color)

val GroupTints: List<GroupTint> = listOf(
    GroupTint(0, "Sage", Color(0xFFD6ECD2), Color(0xFF213A24)),
    GroupTint(1, "Apricot", Color(0xFFFCE0CE), Color(0xFF452A1D)),
    GroupTint(2, "Sky", Color(0xFFD4E7FA), Color(0xFF1C3047)),
    GroupTint(3, "Lavender", Color(0xFFEBDDFB), Color(0xFF332347)),
    GroupTint(4, "Butter", Color(0xFFF6EAC0), Color(0xFF3E3416)),
    GroupTint(5, "Mint", Color(0xFFC8EFE3), Color(0xFF183A31)),
    GroupTint(6, "Rose", Color(0xFFFADCE5), Color(0xFF46222E)),
    GroupTint(7, "Sand", Color(0xFFEDE6D8), Color(0xFF332E24)),
    GroupTint(8, "Periwinkle", Color(0xFFDEE2FD), Color(0xFF23284A)),
    GroupTint(9, "Aqua", Color(0xFFC8ECEF), Color(0xFF17383C)),
    GroupTint(10, "Blush", Color(0xFFFADAD4), Color(0xFF472520)),
    GroupTint(11, "Moss", Color(0xFFE0EAD0), Color(0xFF28361E))
)

fun groupTintColor(tintIndex: Int, darkTheme: Boolean): Color {
    val tint = GroupTints.getOrElse(tintIndex.coerceIn(0, GroupTints.lastIndex)) { GroupTints.first() }
    return if (darkTheme) tint.dark else tint.light
}

val ExpensuChartColors: List<Color> = listOf(
    Color(0xFF347D44),
    Color(0xFFD4623F),
    Color(0xFF356CB3),
    Color(0xFFC28E27),
    Color(0xFF8350A8),
    Color(0xFF2A8A88),
    Color(0xFFC44B73),
    Color(0xFF6B853B)
)
