package app.shlagbaum.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shlagbaum.OpenPhase
import app.shlagbaum.OpenState
import app.shlagbaum.R
import app.shlagbaum.call.SimOption
import app.shlagbaum.data.AppSettings
import app.shlagbaum.data.Gate
import app.shlagbaum.data.Phone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.Shadows.shadowOf
import android.Manifest
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import java.io.File

/** Скриншоты для описания приложения. Пишутся в app/build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val demo = listOf(
        Gate(id = "1", name = "Въезд с Лесной", phone = "+79161234567", icon = "barrier", color = 0),
        Gate(id = "2", name = "Выезд к школе", phone = "+79035550102", icon = "car", color = 1),
        Gate(id = "3", name = "Паркинг −1", phone = "+79257778899", icon = "parking", color = 2, sim = 0),
        Gate(id = "4", name = "Ворота дачи", phone = "+79991112233", icon = "home", color = 3, sim = 1),
    )
    private val sims = listOf(SimOption(0, "SIM 1 · МТС", null), SimOption(1, "SIM 2 · Билайн", null))

    private fun shot(name: String, settleMs: Long = 2500, action: () -> Unit = {}, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalInlineSheets provides true, LocalPreviewSims provides sims) {
                ShlagbaumTheme { content() }
            }
        }
        rule.mainClock.advanceTimeBy(settleMs)
        action()
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Backdrop(content: @Composable BoxScope.() -> Unit) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Bg1, Bg0)))
                .drawBehind {
                    val c = Offset(size.width * 0.9f, 0f)
                    drawCircle(Brush.radialGradient(listOf(Accent.copy(alpha = 0.14f), Color.Transparent), center = c, radius = size.width), radius = size.width, center = c)
                },
            content = content,
        )
    }

    @Composable
    private fun Main(withFab: Boolean = true) {
        Backdrop {
            GateList(
                gates = demo,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 110.dp),
                canPin = true,
                onOpen = {}, onEdit = {}, onShare = {}, onPin = {}, onDelete = {}, onReorder = {},
                holdToCall = true,
                header = { item { Header(onSettings = {}, holdToCall = true) } },
                footer = { item { TipCard("Чтобы открыть, удерживайте карточку, пока она не заполнится. Порядок меняется перетаскиванием за ⋮⋮.") } },
            )
            if (withFab) {
                ExtendedFloatingActionButton(
                    onClick = {},
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Добавить") },
                    containerColor = Accent,
                    contentColor = OnAccent,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                )
            }
        }
    }

    @Composable
    private fun WithSheet(sheet: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize()) {
            Main(withFab = false)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            Box(Modifier.align(Alignment.BottomCenter)) { sheet() }
        }
    }

    @Test fun s1_main() = shot("1_main") { Main() }

    @Test fun s1b_hold() = shot(
        "1b_hold",
        action = {
            rule.onNodeWithText("Въезд с Лесной").performTouchInput { down(center) }
            rule.mainClock.advanceTimeBy(1900)
        },
    ) { Main() }

    @Test fun s2_opened() = shot("2_opened", settleMs = 2400) {
        Box(Modifier.fillMaxSize()) {
            Main(withFab = false)
            OpenOverlay(OpenState(demo[0], OpenPhase.Done, 0L), fallbackMs = 60_000, onDone = {}, onClose = {})
        }
    }

    @Test fun s3_edit() = shot("3_edit") {
        WithSheet { EditGateSheet(initial = demo[3], isNew = false, onDismiss = {}, onSave = {}, onDelete = {}) }
    }

    @Test fun s4_share() = shot("4_share") {
        WithSheet { ShareSheet(gates = demo, onDismiss = {}) }
    }

    @Test fun s5_add() = shot("5_add") {
        WithSheet { AddSheet(onDismiss = {}, onManual = {}, onScan = {}, onPaste = {}) }
    }

    @Test fun s6_settings() {
        // В магазине показываем настроенное приложение: разрешение на сброс звонка уже выдано.
        shadowOf(rule.activity.application).grantPermissions(Manifest.permission.ANSWER_PHONE_CALLS)
        settingsShot()
    }

    private fun settingsShot() = shot("6_settings") {
        WithSheet {
            SettingsSheet(
                settings = AppSettings(autoHangup = true, hangupSeconds = 6, defaultSim = 0),
                gatesCount = demo.size,
                onChange = {},
                onShareAll = {},
                onDismiss = {},
            )
        }
    }

    @Test fun s7_widget() = shot("7_widget") { WidgetScreen() }

    @Composable
    private fun WidgetScreen() {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0F766E), Color(0xFF14532D)), end = Offset(1200f, 2400f))),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("08:15", color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Light)
                Text("Понедельник, 8 декабря", color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp)
                Spacer(Modifier.height(40.dp))
                WidgetMock(demo.take(3), Modifier.padding(horizontal = 20.dp))
            }
        }
    }

    /** Нажатие на виджет или ярлык: экран подтверждения удержанием (как в CallActivity). */
    @Test fun s8_widget_hold() = shot("8_widget_hold") {
        Box(Modifier.fillMaxSize()) {
            WidgetScreen()
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.9f)), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("Удерживайте карточку", style = MaterialTheme.typography.titleLarge, color = TextMain, textAlign = TextAlign.Center)
                    val g = demo[1]
                    GateCardBody(
                        name = g.name, phone = g.phone, icon = g.icon, colorIndex = g.color, sim = g.sim,
                        fill = { 0.62f },
                        modifier = Modifier.clip(CardShape),
                    )
                    TextButton(onClick = {}) { Text("Отмена", color = TextMuted) }
                }
            }
        }
    }

    /** Повторяет вид виджета Glance. */
    @Composable
    private fun WidgetMock(gates: List<Gate>, modifier: Modifier = Modifier) {
        Column(
            modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF0E1526)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Шлагбаумы", color = Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp, bottom = 2.dp))
            gates.forEach { g ->
                Row(
                    Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF1B2540)).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(gateColor(g.color)), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_barrier), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(g.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(Phone.format(g.phone), color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
