package app.shlagbaum.auto.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.shlagbaum.auto.BuildConfig
import app.shlagbaum.auto.MainViewModel
import app.shlagbaum.auto.call.DialMethod
import app.shlagbaum.auto.call.Dialer
import app.shlagbaum.auto.call.Report
import app.shlagbaum.auto.data.Gate
import app.shlagbaum.auto.data.Phone

private enum class Screen { Main, Settings, Diagnostics }

@Composable
fun App(vm: MainViewModel) {
    val context = LocalContext.current
    val gates by vm.gates.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val call by vm.call.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    var screen by rememberSaveable { mutableStateOf(Screen.Main) }
    var editMode by rememberSaveable { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Gate?>(null) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Pair<Gate, DialMethod?>?>(null) }
    var permissionsTick by remember { mutableStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionsTick++
        pending?.let { (gate, force) -> vm.open(gate, force) }
        pending = null
    }

    // Разрешения нужны только там, где звонок идёт через Android; у FYT и Microntek свой канал.
    fun open(gate: Gate, force: DialMethod? = null) {
        val viaAndroid = when (force) {
            null -> Dialer.probe(context).let { !it.fyt && !it.mtc }
            DialMethod.TELECOM, DialMethod.CALL_INTENT -> true
            else -> false
        }
        if (viaAndroid && !Dialer.hasPermissions(context) && (!asked || force != null)) {
            asked = true
            pending = gate to force
            // На некоторых штатных магнитолах окна разрешений нет вовсе — тогда звоним тем, что доступно.
            if (runCatching { permissionLauncher.launch(Dialer.runtimePermissions) }.isFailure) {
                pending = null
                vm.open(gate, force)
            }
        } else {
            vm.open(gate, force)
        }
    }

    fun clipboardText(): String? = runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
    }.getOrNull()

    val editorOpen = creating || editing != null
    BackHandler(enabled = call == null && (editorOpen || editMode || screen != Screen.Main)) {
        when {
            editorOpen -> {
                creating = false
                editing = null
            }
            screen == Screen.Diagnostics -> screen = Screen.Settings
            screen == Screen.Settings -> screen = Screen.Main
            else -> editMode = false
        }
    }

    Box(Modifier.fillMaxSize().background(Bg0)) {
        val list = gates
        when (screen) {
            Screen.Main -> if (list != null) {
                MainScreen(
                    gates = list,
                    editMode = editMode && list.isNotEmpty(),
                    onOpen = { if (editMode) editing = it else open(it) },
                    onAdd = { creating = true },
                    onToggleEdit = { editMode = !editMode },
                    onSettings = { screen = Screen.Settings },
                    holdToCall = settings.holdToCall,
                    holdMs = settings.holdMs,
                    onHoldHint = { vm.say("Удерживайте кнопку ${holdLabel(settings.holdMs)}") },
                )
            }
            Screen.Settings -> SettingsScreen(
                settings = settings,
                version = BuildConfig.VERSION_NAME,
                onChange = { vm.updateSettings(it) },
                onDiagnostics = { screen = Screen.Diagnostics },
                onBack = { screen = Screen.Main },
            )
            Screen.Diagnostics -> {
                val probe = remember(permissionsTick) { Dialer.probe(context) }
                val granted = remember(permissionsTick) { Dialer.hasPermissions(context) }
                val report = remember(probe, granted) { Report.build(probe, Report.interestingPackages(context), granted) }
                DiagnosticsScreen(
                    probe = probe,
                    report = report,
                    testGate = list?.firstOrNull(),
                    hasPermissions = granted,
                    onTest = { m -> list?.firstOrNull()?.let { open(it, m) } },
                    onGrant = {
                        if (runCatching { permissionLauncher.launch(Dialer.runtimePermissions) }.isFailure) {
                            vm.say("На этой магнитоле нет окна разрешений")
                        }
                    },
                    onBack = { screen = Screen.Settings },
                )
            }
        }

        if (editorOpen) {
            EditorScreen(
                initial = editing,
                onSave = {
                    vm.save(it)
                    creating = false
                    editing = null
                },
                onDelete = {
                    vm.delete(it.id)
                    editing = null
                },
                onClose = {
                    creating = false
                    editing = null
                },
                onPasteLink = {
                    val imported = clipboardText()?.let(vm::importLink) == true
                    if (imported) {
                        creating = false
                        editing = null
                    }
                    imported
                },
                clipboardPhone = { clipboardText()?.let(Phone::normalize)?.takeIf(Phone::isValid) },
            )
        }

        call?.let { state ->
            CallOverlay(
                state = state,
                onHangup = vm::hangupNow,
                onClose = vm::dismissCall,
                onDiagnostics = {
                    vm.dismissCall()
                    screen = Screen.Diagnostics
                },
            )
        }

        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp),
        ) {
            Text(
                message.orEmpty(),
                color = Bg0,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(24.dp)).background(TextMain).padding(horizontal = 28.dp, vertical = 16.dp),
            )
        }
    }
}
