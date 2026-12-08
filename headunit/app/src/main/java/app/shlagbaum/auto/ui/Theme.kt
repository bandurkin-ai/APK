package app.shlagbaum.auto.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

val Bg0 = Color(0xFF05070B)
val Bg1 = Color(0xFF0B1019)
val Surface1 = Color(0xFF121826)
val Surface2 = Color(0xFF1B2336)
val Outline = Color(0xFF2A3550)
val TextMain = Color(0xFFF4F7FB)
val TextMuted = Color(0xFF9AA7BD)
val Accent = Color(0xFF22C55E)
val OnAccent = Color(0xFF03200D)
val Danger = Color(0xFFEF4444)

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
    outline = Outline,
    error = Danger,
)

private val base = Typography()
private val typography = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun AutoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
