package app.shlagbaum.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.focusable
import androidx.compose.ui.unit.sp
import app.shlagbaum.data.Gate
import app.shlagbaum.data.Phone

val CardShape = RoundedCornerShape(28.dp)

@Composable
fun Header(onSettings: () -> Unit, holdToCall: Boolean = false, holdMs: Int = HOLD_TO_CALL_MS) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Шлагбаумы", style = MaterialTheme.typography.displaySmall, color = TextMain)
            Spacer(Modifier.height(4.dp))
            Text(if (holdToCall) "Удерживайте карточку ${holdDuration(holdMs)}" else "Нажмите на карточку — и проезжайте", style = MaterialTheme.typography.bodyLarge, color = TextMuted)
        }
        FilledTonalIconButton(
            onClick = onSettings,
            modifier = Modifier.size(52.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Surface2, contentColor = TextMain),
        ) { Icon(Icons.Rounded.Settings, contentDescription = "Настройки") }
    }
}

/** Внешний вид карточки (используется и в списке, и в превью редактора). */
@Composable
fun GateCardBody(
    name: String,
    phone: String,
    icon: String,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    sim: Int = -1,
    fill: () -> Float = { 0f },
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val color = gateColor(colorIndex)
    val fillBrightColor = lerp(color, Color.White, 0.18f)
    Row(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(
                Brush.linearGradient(
                    listOf(color.copy(alpha = 0.26f), Surface1.copy(alpha = 0.95f), Surface1),
                    start = Offset.Zero,
                    end = Offset(900f, 500f),
                ),
            )
            // Заливка при удержании: ярким цветом слева направо.
            .drawBehind {
                val f = fill().coerceIn(0f, 1f)
                if (f > 0f) {
                    val w = size.width * f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(color.copy(alpha = 0.55f), fillBrightColor.copy(alpha = 0.9f)),
                            startX = 0f,
                            endX = w.coerceAtLeast(1f),
                        ),
                        size = Size(w, size.height),
                    )
                }
            }
            .border(1.dp, color.copy(alpha = 0.30f), CardShape)
            .padding(start = 16.dp, top = 18.dp, bottom = 18.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(58.dp)) {
            Box(
                Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(lerp(color, Color.White, 0.15f), lerp(color, Color.Black, 0.30f)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GateIcons.painter(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            if (sim >= 0) {
                Text(
                    "SIM ${sim + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMain,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Surface2)
                        .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 24.sp), color = TextMain, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle ?: (if (phone.isBlank()) "Номер не указан" else Phone.format(phone)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (subtitle != null) TextMain else TextMuted,
                maxLines = 1,
            )
        }
        trailing?.invoke() ?: Spacer(Modifier.width(10.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GateCard(
    gate: Gate,
    canPin: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    dragging: Boolean = false,
    holdToCall: Boolean = false,
    holdMs: Int = HOLD_TO_CALL_MS,
    onHoldHint: () -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val holding by remember { derivedStateOf { progress.value > 0.001f } }
    val full by remember { derivedStateOf { progress.value >= 1f } }
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnHint by rememberUpdatedState(onHoldHint)
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (dragging) 1.03f else if (pressed) 0.965f else 1f, label = "press")
    val lift by animateFloatAsState(if (dragging) 16f else 0f, label = "lift")
    var menu by remember { mutableStateOf(false) }
    val color = gateColor(gate.color)

    Box(
        modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            shadowElevation = lift
            shape = CardShape
            clip = false
        },
    ) {
        GateCardBody(
            name = gate.name,
            phone = gate.phone,
            icon = gate.icon,
            colorIndex = gate.color,
            sim = gate.sim,
            fill = { progress.value },
            subtitle = when {
                !holdToCall || !holding -> null
                full -> "Звоним…"
                else -> "Удерживайте…"
            },
            modifier = Modifier
                .clip(CardShape)
                .then(
                    if (holdToCall) {
                        Modifier
                            .holdToCall(
                                progress = progress,
                                scope = scope,
                                holdMs = holdMs,
                                onStart = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                                onFire = { currentOnOpen() },
                                onTooShort = { currentOnHint() },
                            )
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                stateDescription = when {
                                    full -> "Звоним"
                                    holding -> "Удерживайте"
                                    else -> "Удерживайте ${holdDuration(holdMs)}, чтобы позвонить"
                                }
                                // TalkBack: двойное касание — уже осознанное действие, звоним сразу.
                                onClick(label = "Открыть") { currentOnOpen(); true }
                            }
                            .focusable()
                    } else {
                        Modifier.combinedClickable(
                            interactionSource = interaction,
                            indication = ripple(color = color),
                            onClickLabel = "Открыть",
                            onClick = onOpen,
                        )
                    },
                ),
            trailing = {
                Icon(
                    Icons.Rounded.DragIndicator,
                    contentDescription = "Перетащить",
                    tint = if (dragging) TextMain else TextMuted.copy(alpha = 0.6f),
                    modifier = Modifier.size(width = 28.dp, height = 40.dp).padding(vertical = 8.dp),
                )
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Действия", tint = TextMuted)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Surface2) {
                        MenuItem("Изменить", Icons.Rounded.Edit) { menu = false; onEdit() }
                        MenuItem("Поделиться", Icons.Rounded.Share) { menu = false; onShare() }
                        if (canPin) MenuItem("На рабочий стол", Icons.Rounded.AddToHomeScreen) { menu = false; onPin() }
                        MenuItem("Удалить", Icons.Rounded.Delete, Danger) { menu = false; onDelete() }
                    }
                }
            },
        )
    }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, tint: Color = TextMain, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, color = tint) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = tint) },
        onClick = onClick,
    )
}

@Composable
fun EmptyState(onManual: () -> Unit, onScan: () -> Unit, onPaste: () -> Unit) {
    val t = rememberInfiniteTransition(label = "empty")
    val raise by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "raise",
    )
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Barrier(raise = raise, lamp = lerp(Color(0xFFEF4444), Accent, raise), modifier = Modifier.size(260.dp, 210.dp))
        Text("Пока пусто", style = MaterialTheme.typography.headlineMedium, color = TextMain)
        Spacer(Modifier.height(8.dp))
        Text(
            "Добавьте шлагбаум и открывайте его одним касанием. Приложение просто позвонит на его номер.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onManual,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Ввести номер вручную")
        }
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onScan,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Surface2, contentColor = TextMain),
        ) {
            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Сканировать QR-код")
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onPaste) { Text("Вставить ссылку-приглашение", color = TextMuted) }
    }
}

@Composable
fun TipCard(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Surface1.copy(alpha = 0.7f))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color(0xFFFDE047))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
    }
}

fun plural(n: Int, one: String, few: String, many: String): String {
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> one
        m10 in 2..4 && m100 !in 12..14 -> few
        else -> many
    }
}
