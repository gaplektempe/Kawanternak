package id.kawanternak.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EmeraldPrimary = Color(0xFF059669)
val EmeraldDark = Color(0xFF047857)
val EmeraldContainer = Color(0xFFD1FAE5)
val AmberWarn = Color(0xFFD97706)
val AmberContainer = Color(0xFFFEF3C7)
val BluePool = Color(0xFF0284C7)
val BlueContainer = Color(0xFFE0F2FE)
val RedAlert = Color(0xFFDC2626)
val RedContainer = Color(0xFFFEE2E2)
val SlateBg = Color(0xFFF8FAFC)
val SlateCard = Color(0xFFFFFFFF)

private val KawanTernakColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = BluePool,
    onSecondary = Color.White,
    secondaryContainer = BlueContainer,
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = AmberWarn,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    error = RedAlert,
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = Color(0xFF7F1D1D),
    background = SlateBg,
    onBackground = Color(0xFF0F172A),
    surface = SlateCard,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

@Composable
fun KawanTernakTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KawanTernakColors,
        content = content
    )
}
