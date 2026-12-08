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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shlagbaum.auto.data.Gate
import app.shlagbaum.auto.data.GateIconKeys
import app.shlagbaum.auto.data.Phone

/** Добавление и правка шлагбаума. [initial] == null — новый. */
@Composable
fun EditorScreen(
    initial: Gate?,
    onSave: (Gate) -> Unit,
    onDelete: (Gate) -> Unit,
    onClose: () -> Unit,
    /** Текст из буфера обмена; возвращает true, если это была ссылка и шлагбаумы уже добавлены. */
    onPasteLink: () -> Boolean,
    clipboardPhone: () -> String?,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var icon by remember { mutableStateOf(initial?.icon ?: "barrier") }
    var color by remember { mutableIntStateOf(initial?.color ?: 0) }
    var error by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Bg0).padding(horizontal = 24.dp, vertical = 16.dp)) {
        TopBar(if (initial == null) "Новый шлагбаум" else "Изменить шлагбаум", onClose)
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                BigField(name, { name = it.take(40) }, "Название", KeyboardType.Text)
                BigField(
                    phone,
                    {
                        phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16)
                        error = false
                    },
                    "Номер телефона шлагбаума",
                    KeyboardType.Phone,
                    isError = error,
                )
                if (error) Text("Введите номер: от 3 до 15 цифр", color = Danger, fontSize = 20.sp)
                BigButton(
                    "Вставить из буфера",
                    {
                        if (!onPasteLink()) clipboardPhone()?.let { phone = it }
                    },
                    Modifier.fillMaxWidth(), Icons.Rounded.ContentPaste, Surface2, TextMain, height = 80.dp,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Label("Значок")
                GateIconKeys.all.chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { key ->
                            val selected = key == icon
                            Pressable(
                                { icon = key }, Modifier.size(76.dp), corner = 22.dp,
                                container = if (selected) gateColor(color) else Surface2,
                            ) {
                                Icon(GateIcons.painter(key), contentDescription = key, tint = if (selected) Bg0 else TextMain, modifier = Modifier.size(40.dp))
                            }
                        }
                    }
                }
                Label("Цвет")
                (0 until GateIconKeys.COLORS).chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { i ->
                            Pressable({ color = i }, Modifier.size(76.dp), corner = 38.dp, container = gateColor(i)) {
                                if (i == color) Icon(Icons.Rounded.Check, contentDescription = null, tint = Bg0, modifier = Modifier.size(44.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (initial != null) {
                BigButton(
                    if (confirmDelete) "Точно удалить?" else "Удалить",
                    { if (confirmDelete) onDelete(initial) else confirmDelete = true },
                    Modifier.weight(1f), Icons.Rounded.Delete,
                    if (confirmDelete) Danger else Surface2, if (confirmDelete) Color.White else Danger,
                    height = 96.dp,
                )
            }
            BigButton(
                "Сохранить",
                {
                    if (!Phone.isValid(phone)) {
                        error = true
                    } else {
                        val base = initial ?: Gate(name = "", phone = "")
                        onSave(base.copy(name = name.trim().ifBlank { "Шлагбаум" }, phone = Phone.normalize(phone), icon = icon, color = color))
                    }
                },
                Modifier.weight(2f), Icons.Rounded.Check, height = 96.dp,
            )
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), color = TextMuted, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
}

@Composable
private fun BigField(value: String, onChange: (String) -> Unit, label: String, type: KeyboardType, isError: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 18.sp) },
        singleLine = true,
        isError = isError,
        textStyle = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = TextMain),
        keyboardOptions = KeyboardOptions(
            keyboardType = type,
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        shape = RoundedCornerShape(22.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Accent,
            unfocusedBorderColor = Outline,
            focusedContainerColor = Surface1,
            unfocusedContainerColor = Surface1,
            focusedLabelColor = Accent,
            unfocusedLabelColor = TextMuted,
            cursorColor = Accent,
        ),
        modifier = Modifier.fillMaxWidth().height(96.dp),
    )
}
