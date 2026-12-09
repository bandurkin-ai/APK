package app.shlagbaum.auto.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.shlagbaum.auto.R
import app.shlagbaum.auto.data.AppSettings
import app.shlagbaum.auto.data.Gate
import app.shlagbaum.auto.data.Phone
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    gates: List<Gate>,
    editMode: Boolean,
    onOpen: (Gate) -> Unit,
    onAdd: () -> Unit,
    onToggleEdit: () -> Unit,
    onSettings: () -> Unit,
    holdToCall: Boolean = false,
    onHoldHint: () -> Unit = {},
    holdMs: Long = AppSettings.HOLD_MS,
    /** Только для скриншотов: id плитки и зафиксированная доля заливки. */
    previewHold: Pair<String, Float>? = null,
) {
    Row(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Bg1, Bg0)))) {
        Rail(editMode = editMode, canEdit = gates.isNotEmpty(), onAdd = onAdd, onToggleEdit = onToggleEdit, onSettings = onSettings)
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = 4.dp, top = 16.dp, end = 16.dp, bottom = 16.dp)) {
            if (gates.isEmpty()) EmptyState(onAdd) else Tiles(gates, editMode, holdToCall, holdMs, onOpen, onHoldHint, previewHold)
        }
    }
}

@Composable
private fun Rail(editMode: Boolean, canEdit: Boolean, onAdd: () -> Unit, onToggleEdit: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.width(132.dp).fillMaxHeight().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .padding(top = 4.dp)
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF15803D)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_barrier), contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.weight(1f))
        RailButton(Icons.Rounded.Add, "Добавить", onClick = onAdd)
        RailButton(
            if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
            if (editMode) "Готово" else "Изменить",
            onClick = onToggleEdit,
            active = editMode,
            enabled = canEdit,
        )
        RailButton(Icons.Rounded.Settings, "Настройки", onClick = onSettings)
    }
}

@Composable
private fun RailButton(icon: ImageVector, label: String, onClick: () -> Unit, active: Boolean = false, enabled: Boolean = true) {
    Pressable(
        onClick,
        Modifier.fillMaxWidth().height(104.dp),
        enabled = enabled,
        corner = 26.dp,
        container = if (active) Accent else Surface1,
        outline = if (active) Color.Transparent else Outline.copy(alpha = 0.6f),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = if (active) OnAccent else TextMain, modifier = Modifier.size(42.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, color = if (active) OnAccent else TextMuted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    Pressable(onAdd, Modifier.fillMaxSize(), corner = 40.dp, container = Surface1, outline = Accent.copy(alpha = 0.5f)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Box(Modifier.size(140.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = OnAccent, modifier = Modifier.size(88.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text("Добавьте шлагбаум", color = TextMain, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "Нужны название и номер телефона шлагбаума.\nЗвонок пойдёт через ваш смартфон по Bluetooth.",
                color = TextMuted, fontSize = 22.sp, lineHeight = 30.sp, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Tiles(
    gates: List<Gate>,
    editMode: Boolean,
    holdToCall: Boolean,
    holdMs: Long,
    onOpen: (Gate) -> Unit,
    onHoldHint: () -> Unit,
    previewHold: Pair<String, Float>?,
) {
    val pageList = pages(gates)
    val grid = tileGrid(gates.size)
    if (pageList.size == 1) {
        TileGrid(pageList[0], grid, editMode, holdToCall, holdMs, onOpen, onHoldHint, previewHold, Modifier.fillMaxSize())
        return
    }
    val pagerState = rememberPagerState { pageList.size }
    Column(Modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState, pageSpacing = 16.dp, modifier = Modifier.weight(1f)) { page ->
            TileGrid(pageList[page], grid, editMode, holdToCall, holdMs, onOpen, onHoldHint, previewHold, Modifier.fillMaxSize())
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(pageList.size) { i ->
                val current = i == pagerState.currentPage
                Box(
                    Modifier
                        .padding(horizontal = 6.dp)
                        .size(width = if (current) 36.dp else 12.dp, height = 12.dp)
                        .clip(CircleShape)
                        .background(if (current) Accent else Outline),
                )
            }
        }
    }
}

@Composable
private fun TileGrid(
    items: List<Gate>,
    grid: Grid,
    editMode: Boolean,
    holdToCall: Boolean,
    holdMs: Long,
    onOpen: (Gate) -> Unit,
    onHoldHint: () -> Unit,
    previewHold: Pair<String, Float>?,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(grid.rows) { r ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(grid.cols) { c ->
                    val gate = items.getOrNull(r * grid.cols + c)
                    if (gate != null) {
                        GateTile(
                            gate,
                            editMode,
                            holdToCall = holdToCall,
                            holdMs = holdMs,
                            onClick = { onOpen(gate) },
                            onHoldHint = onHoldHint,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            previewHold = previewHold?.takeIf { it.first == gate.id }?.second,
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Плитка шлагбаума: вся поверхность — одна большая кнопка.
 * С [holdToCall] звонок идёт только после удержания [holdMs] (по умолчанию [AppSettings.HOLD_MS]): плитка заливается цветом слева направо.
 */
@Composable
fun GateTile(
    gate: Gate,
    editMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    holdToCall: Boolean = false,
    onHoldHint: () -> Unit = {},
    previewHold: Float? = null,
    holdMs: Long = AppSettings.HOLD_MS,
) {
    val color = gateColor(gate.color)
    val interaction = remember { MutableInteractionSource() }
    val tapped by interaction.collectIsPressedAsState()
    var holding by remember { mutableStateOf(false) }
    val pressed = tapped || holding
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "tile")
    val shape = RoundedCornerShape(36.dp)
    val hold = holdToCall && !editMode
    val fill = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnHint by rememberUpdatedState(onHoldHint)
    // Жест живёт в pointerInput(Unit) — длительность читаем через State, чтобы смена настройки сразу работала
    val currentHoldMs by rememberUpdatedState(holdMs)
    // null — не держат; иначе сколько секунд осталось
    val holdLeft by remember(previewHold) {
        derivedStateOf {
            val p = previewHold ?: fill.value
            // Пока заливка откатывается после отпускания, подсказку уже не показываем
            if (p > 0f && (holding || previewHold != null)) holdSecondsLeft((p * currentHoldMs).toLong(), currentHoldMs).coerceAtLeast(1) else null
        }
    }
    val action = if (hold) {
        // detectTapGestures: свайп пейджера или уход пальца за плитку отменяет жест — tryAwaitRelease() вернёт false.
        Modifier.pointerInput(Unit) {
            detectTapGestures(onPress = {
                holding = true
                var fired = false
                val job = scope.launch {
                    val start = withFrameMillis { it }
                    // Длительность фиксируем на старте жеста, чтобы заливка не прыгала
                    val total = currentHoldMs
                    var elapsed = 0L
                    while (!holdCompleted(elapsed, total)) {
                        fill.snapTo(holdProgress(elapsed, total))
                        elapsed = withFrameMillis { it } - start
                    }
                    fired = true
                    fill.snapTo(0f)
                    currentOnClick()
                }
                try {
                    if (tryAwaitRelease() && !fired) currentOnHint()
                } finally {
                    holding = false
                    job.cancel()
                    if (!fired) scope.launch { fill.animateTo(0f, tween(200)) }
                }
            })
        }
    } else {
        Modifier.clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
    }
    BoxWithConstraints(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(lerp(Surface2, color, 0.36f), lerp(Surface1, color, 0.08f))))
            .drawBehind {
                val p = previewHold ?: fill.value
                if (p > 0f) drawRect(color.copy(alpha = 0.85f), size = Size(size.width * p, size.height))
            }
            .border(2.dp, color.copy(alpha = if (pressed) 0.95f else 0.45f), shape)
            .then(action),
    ) {
        val unit = min(maxHeight, maxWidth * 0.6f)
        val iconBox = (unit * 0.40f).coerceIn(64.dp, 210.dp)
        val nameDp = (unit * 0.15f).coerceIn(24.dp, 72.dp)
        val pad = (unit * 0.09f).coerceIn(18.dp, 44.dp)
        val density = LocalDensity.current
        val nameSp = with(density) { nameDp.toSp() }
        val phoneSp = with(density) { (nameDp * 0.5f).coerceAtLeast(16.dp).toSp() }
        Column(Modifier.fillMaxSize().padding(pad)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(iconBox).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                    Icon(GateIcons.painter(gate.icon), contentDescription = null, tint = Bg0, modifier = Modifier.size(iconBox * 0.56f))
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(iconBox * 0.52f).clip(CircleShape)
                        .background(if (editMode || holdLeft != null) TextMain else color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (editMode) Icons.Rounded.Edit else Icons.Rounded.Call,
                        contentDescription = null,
                        tint = if (editMode) Bg0 else color,
                        modifier = Modifier.size(iconBox * 0.28f),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            // Тень держит белый текст читаемым и на тёмном фоне, и на яркой заливке
            val base = LocalTextStyle.current
            val textStyle = if (holdLeft != null) base.copy(shadow = Shadow(Bg0.copy(alpha = 0.7f), blurRadius = 8f)) else base
            Text(
                gate.name,
                color = TextMain,
                fontSize = nameSp,
                lineHeight = nameSp * 1.12f,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = textStyle,
            )
            val left = holdLeft
            Text(
                when {
                    editMode -> "Нажмите, чтобы изменить"
                    left != null -> "Держите… $left"
                    else -> Phone.format(gate.phone)
                },
                color = if (left != null) TextMain else TextMuted,
                fontSize = phoneSp,
                fontWeight = if (left != null) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = textStyle,
            )
        }
    }
}
