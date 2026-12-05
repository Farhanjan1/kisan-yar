package pk.farmapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import pk.farmapp.R

// VIP theme — colours taken from the user's own reference screenshots:
// solid deep-green header (ref 01), bright-green dashboard card (ref 04),
// pale-green page background, gold accent.
val FarmGreen = Color(0xFF0B6B3A)
val FarmGreenDark = Color(0xFF084E2A)
val FarmGold = Color(0xFFC9A227)
val FarmCream = Color(0xFFF7F5EF)
val FarmBlue = Color(0xFF1565C0)
val FarmBrown = Color(0xFF6D4C41)

// Reference-design colours (user screenshots 01 / 02 / 04 / 05).
val RefHeaderGreen = Color(0xFF0B7A2E)   // solid header bar, ref 01 + 02
val RefBrightGreen = Color(0xFF17A74A)   // rounded dashboard header card, ref 04
val RefMidGreen = Color(0xFF2E9E5B)      // detail header, ref 02
val RefPaleBg = Color(0xFFEDF6ED)        // pale green page background
val RefProfitPillBg = Color(0xFFDFF3E2)  // light-green profit pill
val RefProfitText = Color(0xFF0B7A2E)
val RefPeachBg = Color(0xFFFFE8C7)       // expense card, ref 05
val RefOrange = Color(0xFFE8821A)
val RefBlue = Color(0xFF1E88E5)
val RefDarkText = Color(0xFF123524)
val RefMuted = Color(0xFF5F6B60)
val RefDivider = Color(0xFFDDE8DD)
val RefError = Color(0xFFB3261E)
val RefSoftGreenBg = Color(0xFFE8F5E9)
val RefSoftGreenBgDeep = Color(0xFFC8E6C9)
val RefSubtitleGold = Color(0xFFFFF3C4)

fun themePrimary(theme: String): Color = when (theme) {
    "blue" -> FarmBlue
    "brown" -> FarmBrown
    "light" -> Color(0xFF8BC34A)
    "teal" -> Color(0xFF26A69A)
    "darkgreen" -> Color(0xFF1B5E20)
    "olive" -> Color(0xFF33691E)
    else -> FarmGreen
}

/** Header green follows the chosen theme colour (default deep green). */
fun headerGreen(theme: String): Color = when (theme) {
    "blue" -> Color(0xFF0D47A1)
    "brown" -> Color(0xFF5D4037)
    "light" -> Color(0xFF7CB342)
    "teal" -> Color(0xFF00897B)
    "darkgreen" -> Color(0xFF1B5E20)
    "olive" -> Color(0xFF33691E)
    else -> RefHeaderGreen
}

// ---------------------------------------------------------------------------
// Typography (v6): Poppins for Latin text. Urdu glyphs fall back to the
// system font per glyph — no Urdu asset font is bundled. Colours and the
// rest of the design system are unchanged.
// ---------------------------------------------------------------------------
private val PoppinsFamily = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

private fun farmTypography(family: FontFamily): Typography {
    val d = Typography()
    fun TextStyle.f() = copy(fontFamily = family)
    return Typography(
        displayLarge = d.displayLarge.f(), displayMedium = d.displayMedium.f(),
        displaySmall = d.displaySmall.f(),
        headlineLarge = d.headlineLarge.f(), headlineMedium = d.headlineMedium.f(),
        headlineSmall = d.headlineSmall.f(),
        titleLarge = d.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleMedium = d.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        titleSmall = d.titleSmall.f(),
        // Unspecified line height: tall scripts (Urdu) and mixed font sizes never clip.
        bodyLarge = d.bodyLarge.copy(fontFamily = family, lineHeight = TextUnit.Unspecified),
        bodyMedium = d.bodyMedium.copy(fontFamily = family, lineHeight = TextUnit.Unspecified),
        bodySmall = d.bodySmall.copy(fontFamily = family, lineHeight = TextUnit.Unspecified),
        labelLarge = d.labelLarge.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        labelMedium = d.labelMedium.f(), labelSmall = d.labelSmall.f()
    )
}

@Composable
fun FarmAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeName: String = "green",
    content: @Composable () -> Unit
) {
    val primary = themePrimary(themeName)
    val lightColors = lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        secondary = FarmGold,
        onSecondary = Color.Black,
        background = RefPaleBg,
        onBackground = RefDarkText
    )
    val darkColors = darkColorScheme(
        primary = Color(0xFF2FA36B),
        onPrimary = Color.Black,
        secondary = FarmGold,
        onSecondary = Color.Black,
        background = Color(0xFF121212),
        onBackground = Color.White,
        surface = Color(0xFF1E1E1E),
        onSurface = Color.White
    )
    val typography = remember { farmTypography(PoppinsFamily) }
    MaterialTheme(
        colorScheme = if (darkTheme) darkColors else lightColors,
        typography = typography,
        content = content
    )
}
