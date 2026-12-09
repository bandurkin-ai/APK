@file:OptIn(ExperimentalMaterial3Api::class)

package app.shlagbaum.ui

import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.shlagbaum.MainViewModel
import app.shlagbaum.OpenPhase
import app.shlagbaum.OpenState
import app.shlagbaum.call.Caller
import app.shlagbaum.call.Shortcuts
import app.shlagbaum.data.Gate
import app.shlagbaum.data.ShareLink
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch

@Composable
fun MainScreen(vm: MainViewModel) {
    val gatesOrNull by vm.gates.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val pendingImport by vm.pendingImport.collectAsStateWithLifecycle()
    val open by vm.open.collectAsStateWithLifecycle()
    val savedGates = gatesOrNull.orEmpty()
    val gates = savedGates

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val canPin = remember { Shortcuts.canPin(context) }

    var editing by remember { mutableStateOf<Gate?>(null) }
    var editingIsNew by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf<List<Gate>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var pendingCall by remember { mutableStateOf<Gate?>(null) }
    var lastOpen by remember { mutableStateOf<OpenState?>(null) }
    if (open != null) lastOpen = open

    fun message(text: String) {
        scope.launch { snackbar.showSnackbar(text) }
    }

    fun placeCall(gate: Gate) {
        if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        vm.startOpening(gate)
        if (!Caller.call(context, gate, settings)) {
            vm.closeOverlay()
            message("Не удалось позвонить")
        }
    }

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val gate = pendingCall
        pendingCall = null
        if (gate != null) {
            if (Caller.hasCallPermission(context)) placeCall(gate)
            else message("Без разрешения на звонки шлагбаум не открыть")
        }
    }

    fun openGate(gate: Gate) {
        // Уже звоним (например, два пальца на двух карточках) — второй звонок не нужен.
        if (vm.open.value?.phase == OpenPhase.Calling) return
        val missing = Caller.requiredPermissions(settings, gate).filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) placeCall(gate) else {
            pendingCall = gate
            permissions.launch(missing.toTypedArray())
        }
    }

    fun handleScanned(text: String?) {
        val parsed = text?.let(ShareLink::parse)
        if (parsed != null) vm.offerImport(parsed) else message("Это не QR-код шлагбаума")
    }

    fun scanQr() {
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { handleScanned(it.rawValue) }
            .addOnFailureListener { message("Сканер недоступен. Отсканируйте код обычной камерой телефона") }
    }

    fun pasteLink() {
        val parsed = clipboard.getText()?.text?.let(ShareLink::parse)
        if (parsed != null) vm.offerImport(parsed) else message("В буфере обмена нет ссылки на шлагбаум")
    }

    fun newGate() {
        editing = Gate(name = "", phone = "", color = gates.size % GatePalette.size)
        editingIsNew = true
    }

    fun deleteGate(gate: Gate) {
        vm.delete(gate) { index ->
            scope.launch {
                val r = snackbar.showSnackbar("«${gate.name}» удалён", actionLabel = "Вернуть", duration = SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) vm.restore(gate, index)
            }
        }
    }

    // Вернулись из звонилки — показываем «Готово!»
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val o = vm.open.value
        if (o != null && o.phase == OpenPhase.Calling && System.currentTimeMillis() - o.startedAt > 1200) vm.markOpened()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Bg1, Bg0)))
            .drawBehind {
                val c = Offset(size.width * 0.9f, 0f)
                drawCircle(
                    Brush.radialGradient(listOf(Accent.copy(alpha = 0.14f), Color.Transparent), center = c, radius = size.width),
                    radius = size.width,
                    center = c,
                )
            },
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                if (gates.isNotEmpty()) {
                    ExtendedFloatingActionButton(
                        onClick = { showAdd = true },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Добавить") },
                        containerColor = Accent,
                        contentColor = OnAccent,
                        shape = RoundedCornerShape(20.dp),
                    )
                }
            },
        ) { pad ->
            GateList(
                gates = gates,
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = pad.calculateTopPadding() + 12.dp,
                    bottom = pad.calculateBottomPadding() + 110.dp,
                ),
                canPin = canPin,
                onOpen = ::openGate,
                onEdit = { editing = it; editingIsNew = false },
                onShare = { sharing = listOf(it) },
                onPin = { if (!Shortcuts.pin(context, it)) message("Лаунчер не поддерживает ярлыки") },
                onDelete = ::deleteGate,
                onReorder = { vm.reorder(it) },
                holdToCall = settings.holdToCall,
                holdMs = settings.holdMs,
                onHoldHint = {
                    snackbar.currentSnackbarData?.dismiss()
                    message("Удерживайте карточку ${holdDuration(settings.holdMs)}, чтобы позвонить")
                },
                header = {
                    item(key = "header") { Header(onSettings = { showSettings = true }, holdToCall = settings.holdToCall, holdMs = settings.holdMs) }
                    if (gatesOrNull != null && savedGates.isEmpty()) {
                        item(key = "empty") { EmptyState(onManual = ::newGate, onScan = ::scanQr, onPaste = ::pasteLink) }
                    }
                },
                footer = {
                    if (gates.isNotEmpty()) {
                        item(key = "tip") {
                            TipCard(
                                if (settings.holdToCall) {
                                    "Чтобы открыть, удерживайте карточку ${holdDuration(settings.holdMs)}. Порядок меняется перетаскиванием за ⋮⋮. Виджет «Шлагбаумы» открывает, не заходя в приложение."
                                } else {
                                    "Чтобы поменять порядок, зажмите карточку и перетащите. Виджет «Шлагбаумы» на рабочем столе открывает, не заходя в приложение."
                                },
                            )
                        }
                    }
                },
            )
        }

        AnimatedVisibility(visible = open != null, enter = fadeIn(), exit = fadeOut()) {
            lastOpen?.let { state ->
                OpenOverlay(
                    state = state,
                    fallbackMs = (settings.hangupSeconds + 6) * 1000L,
                    onDone = vm::markOpened,
                    onClose = vm::closeOverlay,
                )
            }
        }
    }

    if (open != null) BackHandler { vm.closeOverlay() }

    if (showAdd) {
        AddSheet(
            onDismiss = { showAdd = false },
            onManual = { showAdd = false; newGate() },
            onScan = { showAdd = false; scanQr() },
            onPaste = { showAdd = false; pasteLink() },
        )
    }
    editing?.let { gate ->
        EditGateSheet(
            initial = gate,
            isNew = editingIsNew,
            onDismiss = { editing = null },
            onSave = { vm.save(it); editing = null },
            onDelete = if (editingIsNew) null else ({ editing = null; deleteGate(gate) }),
        )
    }
    sharing?.let { list -> ShareSheet(list, onDismiss = { sharing = null }) }
    if (showSettings) {
        SettingsSheet(
            settings = settings,
            gatesCount = gates.size,
            onChange = { vm.updateSettings(it) },
            onShareAll = { showSettings = false; sharing = gates },
            onDismiss = { showSettings = false },
        )
    }
    pendingImport?.let { list ->
        ImportDialog(
            gates = list,
            onConfirm = {
                val n = list.size
                vm.confirmImport()
                message("Добавлено: $n ${plural(n, "шлагбаум", "шлагбаума", "шлагбаумов")}")
            },
            onDismiss = vm::dismissImport,
        )
    }
}
