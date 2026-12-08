package app.shlagbaum.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Bg0 = Color(0xFF070B14)
val Bg1 = Color(0xFF0E1526)
val Surface1 = Color(0xFF131B2E)
val Surface2 = Color(0xFF1B2540)
val TextMain = Color(0xFFF1F5F9)
val TextMuted = Color(0xFF94A3B8)
val Accent = Color(0xFF22C55E)
val OnAccent = Color(0xFF03200D)
val Danger = Color(0xFFF87171)

val GatePalette = listOf(
    Color(0xFF22C55E), // изумруд
    Color(0xFF38BDF8), // небо
    Color(0xFFA78BFA), // фиалка
    Color(0xFFF59E0B), // янтарь
    Color(0xFFFB7185), // роза
    Color(0xFF2DD4BF), // бирюза
    Color(0xFF818CF8), // индиго
    Color(0xFFFB923C), // апельсин
)

fun gateColor(index: Int): Color = GatePalette[index.mod(GatePalette.size)]

private val scheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    secondary = Color(0xFF38BDF8),
    background = Bg0,
    onBackground = TextMain,
    surface = Surface1,
    onSurface = TextMain,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = Bg0,
    surfaceContainerLow = Bg1,
    surfaceContainer = Surface1,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Color(0xFF243052),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Danger,
)

private val base = Typography()
private val typography = base.copy(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun ShlagbaumTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
