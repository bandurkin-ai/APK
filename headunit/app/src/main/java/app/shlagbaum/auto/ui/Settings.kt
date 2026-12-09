package app.shlagbaum.auto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.Dp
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
                        label = "${settings.hangupSeconds} с",
                        active = settings.autoHangup,
                        canDecrease = settings.hangupSeconds > AppSettings.MIN_SECONDS,
                        canIncrease = settings.hangupSeconds < AppSettings.MAX_SECONDS,
                        onDecrease = { onChange { it.copy(hangupSeconds = it.hangupSeconds - 1) } },
                        onIncrease = { onChange { it.copy(hangupSeconds = it.hangupSeconds + 1) } },
                    )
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
                    Title("Время удержания")
                    Hint("Сколько держать кнопку до вызова")
                }
                Spacer(Modifier.width(12.dp))
                Stepper(
                    label = holdLabel(settings.holdMs),
                    active = settings.holdToCall,
                    canDecrease = settings.holdMs > AppSettings.HOLD_MIN_MS,
                    canIncrease = settings.holdMs < AppSettings.HOLD_MAX_MS,
                    onDecrease = { onChange { it.copy(holdMs = (it.holdMs - AppSettings.HOLD_STEP_MS).coerceAtLeast(AppSettings.HOLD_MIN_MS)) } },
                    onIncrease = { onChange { it.copy(holdMs = (it.holdMs + AppSettings.HOLD_STEP_MS).coerceAtMost(AppSettings.HOLD_MAX_MS)) } },
                    labelWidth = 168.dp,
                )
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

/** Крупные «−» / «+» со значением между ними; при [active] = false всё неактивно. */
@Composable
private fun Stepper(
    label: String,
    active: Boolean,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    labelWidth: Dp = 104.dp,
) {
    SquareButton(Icons.Rounded.Remove, "Меньше", onDecrease, size = 80.dp, container = Surface2, enabled = active && canDecrease)
    Text(
        label,
        color = if (active) TextMain else TextMuted,
        fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
        maxLines = 1, softWrap = false,
        modifier = Modifier.width(labelWidth),
    )
    SquareButton(Icons.Rounded.Add, "Больше", onIncrease, size = 80.dp, container = Surface2, enabled = active && canIncrease)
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
