@file:OptIn(ExperimentalMaterial3Api::class)

package app.shlagbaum.ui

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.shlagbaum.R
import app.shlagbaum.call.Caller
import app.shlagbaum.call.SimOption
import app.shlagbaum.data.AppSettings
import app.shlagbaum.data.Gate
import app.shlagbaum.data.Phone
import app.shlagbaum.data.ShareLink
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlin.math.roundToInt

/** true — шторки рисуются прямо в разметке (для скриншотов). */
val LocalInlineSheets = staticCompositionLocalOf { false }

/** Подставные SIM-карты для скриншотов. */
val LocalPreviewSims = staticCompositionLocalOf<List<SimOption>?> { null }

@Composable
private fun Sheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (LocalInlineSheets.current) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Surface1),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.padding(vertical = 14.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(TextMuted.copy(alpha = 0.5f)))
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), content = content)
        }
        return
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface1,
        contentColor = TextMain,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            content = content,
        )
    }
}

@Composable
private fun SheetTitle(text: String, subtitle: String? = null) {
    Text(text, style = MaterialTheme.typography.headlineSmall, color = TextMain)
    if (subtitle != null) {
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
    }
    Spacer(Modifier.height(20.dp))
}

// ───────────────────────── Добавление ─────────────────────────

@Composable
fun AddSheet(onDismiss: () -> Unit, onManual: () -> Unit, onScan: () -> Unit, onPaste: () -> Unit) {
    Sheet(onDismiss) {
        SheetTitle("Добавить шлагбаум", "Выберите удобный способ")
        ActionRow(Icons.Rounded.Edit, "Ввести вручную", "Название и номер телефона шлагбаума", Accent, onManual)
        Spacer(Modifier.height(10.dp))
        ActionRow(Icons.Rounded.QrCodeScanner, "Сканировать QR-код", "Код с телефона соседа или с объявления", Color(0xFF38BDF8), onScan)
        Spacer(Modifier.height(10.dp))
        ActionRow(Icons.Rounded.ContentPaste, "Вставить ссылку", "Если ссылку прислали в мессенджере", Color(0xFFA78BFA), onPaste)
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Surface2)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = color) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextMain)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextMuted)
    }
}

// ───────────────────────── Редактор ─────────────────────────

@Composable
fun EditGateSheet(
    initial: Gate,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (Gate) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var phone by rememberSaveable { mutableStateOf(initial.phone) }
    var icon by rememberSaveable { mutableStateOf(initial.icon) }
    var color by rememberSaveable { mutableIntStateOf(initial.color) }
    var sim by rememberSaveable { mutableIntStateOf(initial.sim) }
    var tried by remember { mutableStateOf(false) }
    val nameErr = tried && name.isBlank()
    val phoneErr = tried && !Phone.isValid(phone)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = gateColor(color),
        focusedLabelColor = gateColor(color),
        cursorColor = gateColor(color),
        unfocusedBorderColor = Color(0xFF334155),
    )

    Sheet(onDismiss) {
        SheetTitle(if (isNew) "Новый шлагбаум" else "Шлагбаум")
        GateCardBody(name.ifBlank { "Название" }, Phone.normalize(phone), icon, color, sim = sim)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(40) },
            label = { Text("Название") },
            placeholder = { Text("Например, Въезд со стороны парка") },
            singleLine = true,
            isError = nameErr,
            supportingText = if (nameErr) { { Text("Введите название") } } else null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { v -> phone = v.filter { it.isDigit() || it in "+()- " }.take(22) },
            label = { Text("Номер шлагбаума") },
            placeholder = { Text("+7 900 000-00-00") },
            leadingIcon = { Icon(Icons.Rounded.Call, contentDescription = null) },
            singleLine = true,
            isError = phoneErr,
            supportingText = { Text(if (phoneErr) "Проверьте номер" else "Номер SIM-карты в GSM-модуле шлагбаума") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Text("Иконка", style = MaterialTheme.typography.titleSmall, color = TextMuted)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GateIcons.keys.forEach { key ->
                val selected = key == icon
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (selected) gateColor(color) else Surface2)
                        .clickable { icon = key },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(GateIcons.painter(key), contentDescription = null, tint = if (selected) Color.White else TextMuted, modifier = Modifier.size(26.dp))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Цвет", style = MaterialTheme.typography.titleSmall, color = TextMuted)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GatePalette.forEachIndexed { i, c ->
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(c)
                        .then(if (i == color) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                        .clickable { color = i },
                    contentAlignment = Alignment.Center,
                ) {
                    if (i == color) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("SIM-карта для звонка", style = MaterialTheme.typography.titleSmall, color = TextMuted)
        Spacer(Modifier.height(10.dp))
        SimPicker(selected = sim, noneLabel = "По умолчанию") { sim = it }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                tried = true
                if (name.isNotBlank() && Phone.isValid(phone)) {
                    onSave(initial.copy(name = name.trim(), phone = Phone.normalize(phone), icon = icon, color = color, sim = sim))
                }
            },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = gateColor(color), contentColor = Color.White),
        ) { Text("Сохранить") }
        if (onDelete != null) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = Danger)
                Spacer(Modifier.width(8.dp))
                Text("Удалить", color = Danger)
            }
        }
    }
}

// ───────────────────────── Поделиться ─────────────────────────

private fun qrBitmap(text: String, size: Int = 640): ImageBitmap {
    val hints = mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    val px = IntArray(m.width * m.height)
    for (y in 0 until m.height) for (x in 0 until m.width) {
        px[y * m.width + x] = if (m[x, y]) 0xFF0B1220.toInt() else 0xFFFFFFFF.toInt()
    }
    return Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
fun ShareSheet(gates: List<Gate>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val link = remember(gates) { ShareLink.build(gates) }
    val qr = remember(link) { qrBitmap(link) }
    Sheet(onDismiss) {
        SheetTitle(
            if (gates.size == 1) gates[0].name else "Все шлагбаумы · ${gates.size}",
            "Покажите код соседу или отправьте ссылку",
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(280.dp).clip(RoundedCornerShape(32.dp)).background(Color.White).padding(22.dp),
            ) {
                Image(qr, contentDescription = "QR-код", modifier = Modifier.fillMaxSize(), filterQuality = FilterQuality.None)
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, ShareLink.shareText(gates))
                context.startActivity(Intent.createChooser(send, "Поделиться шлагбаумом"))
            },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Icon(Icons.Rounded.Send, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Отправить ссылкой")
        }
        Spacer(Modifier.height(16.dp))
        TipCard("Сосед сканирует код в приложении «Шлагбаум +» (Добавить → QR-код). Его номер должен быть в списке разрешённых у шлагбаума.")
    }
}

// ───────────────────────── Настройки ─────────────────────────

@Composable
fun SettingsSheet(
    settings: AppSettings,
    gatesCount: Int,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onShareAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var hangupGranted by remember { mutableStateOf(Caller.canHangup(context)) }
    val hangupPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        hangupGranted = ok
        if (ok) onChange { it.copy(autoHangup = true) }
    }
    var holdMs by remember(settings.holdMs) { mutableFloatStateOf(settings.holdMs.toFloat()) }
    var seconds by remember(settings.hangupSeconds) { mutableFloatStateOf(settings.hangupSeconds.toFloat()) }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }

    Sheet(onDismiss) {
        SheetTitle("Настройки")

        SettingsCard {
            SwitchRow(
                icon = Icons.Rounded.Timer,
                title = "Автосброс звонка",
                subtitle = if (Caller.hangupSupported()) "Положить трубку через ${seconds.roundToInt()} сек" else "Доступно на Android 9 и новее",
                checked = settings.autoHangup && Caller.hangupSupported(),
                enabled = Caller.hangupSupported(),
            ) { on ->
                if (on && !Caller.canHangup(context)) hangupPerm.launch(Manifest.permission.ANSWER_PHONE_CALLS)
                else onChange { it.copy(autoHangup = on) }
            }
            AnimatedVisibility(settings.autoHangup && Caller.hangupSupported()) {
                Column {
                    Slider(
                        value = seconds,
                        onValueChange = { seconds = it },
                        onValueChangeFinished = { onChange { s -> s.copy(hangupSeconds = seconds.roundToInt()) } },
                        valueRange = 3f..15f,
                        colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent),
                    )
                    if (!hangupGranted) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Danger.copy(alpha = 0.12f))
                                .clickable { hangupPerm.launch(Manifest.permission.ANSWER_PHONE_CALLS) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = Danger, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Нет разрешения класть трубку. Нажмите, чтобы разрешить",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMain,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        "Шлагбаум узнаёт номер по входящему вызову, брать трубку ему не нужно. Если не срабатывает — увеличьте время.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SettingsCard {
            IconTitle(Icons.Rounded.SimCard, "SIM-карта по умолчанию", "Для шлагбаумов, где SIM не выбрана отдельно")
            Spacer(Modifier.height(10.dp))
            SimPicker(selected = settings.defaultSim, noneLabel = "Как в системе") { slot -> onChange { it.copy(defaultSim = slot) } }
        }
        Spacer(Modifier.height(12.dp))

        SettingsCard {
            SwitchRow(
                icon = Icons.Rounded.TouchApp,
                title = "Открывать удержанием",
                subtitle = "Звонок — только после удержания карточки, в том числе в виджете и ярлыках. Защита от случайного нажатия",
                checked = settings.holdToCall,
            ) { on -> onChange { it.copy(holdToCall = on) } }
            AnimatedVisibility(settings.holdToCall) {
                Column {
                Spacer(Modifier.height(10.dp))
                Text("Время нажатия", style = MaterialTheme.typography.bodyMedium, color = TextMain)
                Slider(
                    value = holdMs,
                    onValueChange = { holdMs = it },
                    onValueChangeFinished = { onChange { s -> s.copy(holdMs = holdMs.roundToInt()) } },
                    valueRange = 1000f..5000f,
                    steps = 7,
                    colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent),
                    modifier = Modifier.semantics { contentDescription = "Время нажатия" },
                )
                Row(Modifier.fillMaxWidth()) {
                    Text("Короче", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Spacer(Modifier.weight(1f))
                    Text("Дольше", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SettingsCard {
            SwitchRow(
                icon = Icons.Rounded.Vibration,
                title = "Вибро-отклик",
                subtitle = "Лёгкая вибрация при нажатии",
                checked = settings.haptics,
            ) { on -> onChange { it.copy(haptics = on) } }
        }

        if (gatesCount > 0) {
            Spacer(Modifier.height(12.dp))
            ActionRow(Icons.Rounded.Share, "Поделиться всеми", "Один QR-код со всеми шлагбаумами", Accent, onShareAll)
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "Без регистрации и рекламы. Все данные хранятся только на этом телефоне.\nВерсия $version",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Surface2).padding(16.dp),
        content = content,
    )
}

@Composable
private fun IconTitle(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Accent)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextMain)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTitle(icon, title, subtitle, Modifier.weight(1f))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Accent, checkedThumbColor = Color.White),
        )
    }
}

/** Выбор SIM: сам запрашивает разрешение и показывает реальные SIM телефона. */
@Composable
fun SimPicker(selected: Int, noneLabel: String, onSelect: (Int) -> Unit) {
    val context = LocalContext.current
    val preview = LocalPreviewSims.current
    var granted by remember { mutableStateOf(preview != null || Caller.canReadSims(context)) }
    var sims by remember { mutableStateOf(preview ?: Caller.sims(context)) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) sims = Caller.sims(context)
    }
    when {
        !granted -> FilledTonalButton(
            onClick = { perm.launch(Manifest.permission.READ_PHONE_STATE) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Surface2, contentColor = TextMain),
        ) {
            Icon(Icons.Rounded.SimCard, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Показать SIM-карты")
        }
        sims.isEmpty() -> Text("SIM-карты не найдены", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        else -> {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimChip(noneLabel, selected < 0) { onSelect(-1) }
                sims.forEach { sim -> SimChip(sim.label, selected == sim.slot) { onSelect(sim.slot) } }
            }
            if (sims.size == 1) {
                Spacer(Modifier.height(6.dp))
                Text("В телефоне одна SIM-карта", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }
    }
}

@Composable
private fun SimChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(14.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Accent.copy(alpha = 0.2f),
            selectedLabelColor = Accent,
            labelColor = TextMuted,
        ),
    )
}

// ───────────────────────── Импорт ─────────────────────────

@Composable
fun ImportDialog(gates: List<Gate>, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val n = gates.size
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        icon = { Icon(painterResource(R.drawable.ic_barrier), contentDescription = null, tint = Accent, modifier = Modifier.size(36.dp)) },
        title = {
            Text(
                if (n == 1) "Добавить шлагбаум?" else "Добавить $n ${plural(n, "шлагбаум", "шлагбаума", "шлагбаумов")}?",
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                gates.take(8).forEach { g ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(gateColor(g.color)))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(g.name, style = MaterialTheme.typography.titleMedium, color = TextMain)
                            Text(Phone.format(g.phone), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                }
                if (n > 8) Text("и ещё ${n - 8}", color = TextMuted)
            }
        },
        confirmButton = { Button(onClick = onConfirm, shape = RoundedCornerShape(14.dp)) { Text("Добавить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = TextMuted) } },
    )
}
