package app.shlagbaum.auto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shlagbaum.auto.call.DialMethod
import app.shlagbaum.auto.data.AppSettings

@Composable
fun SettingsScreen(
    settings: AppSettings,
    version: String,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onDiagnostics: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Bg0).padding(horizontal = 24.dp, vertical = 16.dp)) {
        TopBar("Настройки", onBack) {
            Text("версия $version", color = TextMuted, fontSize = 18.sp)
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Card(Modifier.weight(1f)) {
                    Column(Modifier.weight(1f)) {
                        Title("Автосброс звонка")
                        Hint("Трубка кладётся сама, деньги не списываются")
                    }
                    Spacer(Modifier.width(12.dp))
                    Toggle(settings.autoHangup) { on -> onChange { it.copy(autoHangup = on) } }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.weight(1f)) {
                        Title("Задержка")
                        Hint("Через сколько класть трубку")
                    }
                    Stepper(
                        active = settings.autoHangup,
                        canDecrease = settings.hangupSeconds > AppSettings.MIN_SECONDS,
                        canIncrease = settings.hangupSeconds < AppSettings.MAX_SECONDS,
                        onDecrease = { onChange { it.copy(hangupSeconds = it.hangupSeconds - 1) } },
                        onIncrease = { onChange { it.copy(hangupSeconds = it.hangupSeconds + 1) } },
                    ) {
                        Text(
                            "${settings.hangupSeconds} с",
                            color = if (settings.autoHangup) TextMain else TextMuted,
                            fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                            maxLines = 1, softWrap = false,
                            modifier = Modifier.width(104.dp),
                        )
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Title("Защита от случайного нажатия")
                    Hint("Вызов после удержания кнопки")
                }
                Spacer(Modifier.width(12.dp))
                Toggle(settings.holdToCall) { on -> onChange { it.copy(holdToCall = on) } }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Title("Время нажатия")
                    Hint("Как долго держать кнопку для вызова")
                }
                Spacer(Modifier.width(12.dp))
                Stepper(
                    active = settings.holdToCall,
                    canDecrease = settings.holdMs > AppSettings.HOLD_MIN_MS,
                    canIncrease = settings.holdMs < AppSettings.HOLD_MAX_MS,
                    onDecrease = { onChange { it.copy(holdMs = (it.holdMs - AppSettings.HOLD_STEP_MS).coerceAtLeast(AppSettings.HOLD_MIN_MS)) } },
                    onIncrease = { onChange { it.copy(holdMs = (it.holdMs + AppSettings.HOLD_STEP_MS).coerceAtMost(AppSettings.HOLD_MAX_MS)) } },
                    decreaseDescription = "Короче",
                    increaseDescription = "Дольше",
                ) {
                    LevelBar(level = holdLevel(settings.holdMs), total = HOLD_LEVELS, active = settings.holdToCall)
                }
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Surface1).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Title("Способ звонка")
                DialMethod.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { m ->
                            val selected = m == settings.method
                            Pressable(
                                { onChange { it.copy(method = m) } },
                                Modifier.weight(1f).height(88.dp),
                                corner = 22.dp,
                                container = if (selected) Accent else Surface2,
                            ) {
                                Text(
                                    m.title,
                                    color = if (selected) OnAccent else TextMain,
                                    fontSize = 24.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
                            }
                        }
                    }
                }
                Hint(settings.method.hint)
            }
            BigButton("Проверка магнитолы", onDiagnostics, Modifier.fillMaxWidth(), Icons.Rounded.Tune, Surface2, TextMain, height = 96.dp)
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier.height(128.dp).clip(RoundedCornerShape(28.dp)).background(Surface1).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun Title(text: String) {
    Text(text, color = TextMain, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Hint(text: String) {
    Text(text, color = TextMuted, fontSize = 18.sp, lineHeight = 24.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

/** Крупные «−» / «+» со значением [value] между ними; при [active] = false кнопки неактивны. */
@Composable
private fun Stepper(
    active: Boolean,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseDescription: String = "Меньше",
    increaseDescription: String = "Больше",
    value: @Composable () -> Unit,
) {
    SquareButton(Icons.Rounded.Remove, decreaseDescription, onDecrease, size = 80.dp, container = Surface2, enabled = active && canDecrease)
    value()
    SquareButton(Icons.Rounded.Add, increaseDescription, onIncrease, size = 80.dp, container = Surface2, enabled = active && canIncrease)
}

/** Шкала без цифр: [level] из [total] делений закрашены; при [active] = false — приглушённая. */
@Composable
private fun LevelBar(level: Int, total: Int, active: Boolean) {
    val filled = if (active) Accent else TextMuted
    Row(
        Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { i ->
            Box(
                Modifier.width(16.dp).height(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (i < level) filled else Surface2),
            )
        }
    }
}

/** Крупный переключатель «Вкл / Выкл». */
@Composable
private fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    Pressable(
        { onChange(!on) },
        Modifier.width(132.dp).height(80.dp),
        corner = 40.dp,
        container = if (on) Accent else Surface2,
    ) {
        Text(if (on) "Вкл" else "Выкл", color = if (on) OnAccent else Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
    }
}
