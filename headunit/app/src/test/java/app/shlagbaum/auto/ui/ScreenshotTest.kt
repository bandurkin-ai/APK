package app.shlagbaum.auto.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import app.shlagbaum.auto.CallPhase
import app.shlagbaum.auto.CallState
import app.shlagbaum.auto.call.DialMethod
import app.shlagbaum.auto.call.Probe
import app.shlagbaum.auto.data.AppSettings
import app.shlagbaum.auto.data.Gate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Скриншоты экранов в размере типичной магнитолы (1024×600 dp). Пишутся в app/build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1024dp-h600dp-land-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val demo = listOf(
        Gate(id = "1", name = "Въезд с Лесной", phone = "+79161234567", icon = "barrier", color = 0),
        Gate(id = "2", name = "Выезд к школе", phone = "+79035550102", icon = "car", color = 1),
        Gate(id = "3", name = "Паркинг −1", phone = "+79257778899", icon = "parking", color = 2),
        Gate(id = "4", name = "Ворота дачи", phone = "+79991112233", icon = "home", color = 3),
    )

    private fun shot(name: String, settleMs: Long = 600, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { AutoTheme { content() } }
        rule.mainClock.advanceTimeBy(settleMs)
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Main(gates: List<Gate>, editMode: Boolean = false, previewHold: Pair<String, Float>? = null) {
        MainScreen(
            gates, editMode, onOpen = {}, onAdd = {}, onToggleEdit = {}, onSettings = {},
            holdToCall = true, previewHold = previewHold,
        )
    }

    @Test fun s1_main() = shot("1_main") { Main(demo) }

    @Test fun s2_two() = shot("2_two") { Main(demo.take(2)) }

    @Test fun s3_one() = shot("3_one") { Main(demo.take(1)) }

    @Test fun s4_six() = shot("4_six") {
        Main(
            demo + listOf(
                Gate(id = "5", name = "Офис, шлагбаум во двор", phone = "+79160001122", icon = "office", color = 4),
                Gate(id = "6", name = "Склад", phone = "+79160003344", icon = "truck", color = 5),
            ),
        )
    }

    @Test fun s5_empty() = shot("5_empty") { Main(emptyList()) }

    @Test fun s6_calling() = shot("6_calling", settleMs = 2600) {
        CallOverlay(CallState(demo[0], CallPhase.Ringing, DialMethod.FYT, canHangup = true, autoMs = 8000), {}, {}, {})
    }

    @Test fun s7_manual() = shot("7_manual") {
        CallOverlay(CallState(demo[1], CallPhase.Manual, DialMethod.DIAL_INTENT), {}, {}, {})
    }

    @Test fun s8_failed() = shot("8_failed") {
        CallOverlay(CallState(demo[2], CallPhase.Failed), {}, {}, {})
    }

    @Test fun s9_edit_mode() = shot("9_edit_mode") { Main(demo, editMode = true) }

    @Test fun s10_editor() = shot("10_editor") {
        EditorScreen(demo[3], onSave = {}, onDelete = {}, onClose = {}, onPasteLink = { false }, clipboardPhone = { null })
    }

    @Test fun s11_settings() = shot("11_settings") {
        SettingsScreen(AppSettings(hangupSeconds = 8), "1.0.1", onChange = {}, onDiagnostics = {}, onBack = {})
    }

    @Test fun s12_diagnostics() = shot("12_diagnostics") {
        val probe = Probe(fyt = true, btDialPackage = "com.syu.bt", dialHandlers = listOf("com.syu.bt", "com.android.dialer"))
        DiagnosticsScreen(
            probe = probe,
            report = "Шлагбаум Авто 1.0.1\nFYT UIS7862 (ums512_1h10, sp7862)\nAndroid 11, SDK 30\nFYT: да; MTC: нет; HFP: нет\nCALL: -\nDIAL: com.syu.bt, com.android.dialer\nАвто: FYT>DIAL_INTENT\nПакеты: com.syu.bt, com.syu.ms",
            testGate = demo[0],
            hasPermissions = false,
            onTest = {}, onGrant = {}, onBack = {},
        )
    }

    // Плитка «Выезд к школе» удерживается: заливка на 60 %, подпись «Держите…»
    @Test fun s13_hold() = shot("13_hold") { Main(demo, previewHold = "2" to 0.6f) }
}
