package app.shlagbaum.auto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shlagbaum.auto.call.DialMethod
import app.shlagbaum.auto.call.Probe
import app.shlagbaum.auto.data.Gate
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Что нашлось на магнитоле, тест каждого способа и QR с отчётом. */
@Composable
fun DiagnosticsScreen(
    probe: Probe,
    report: String,
    testGate: Gate?,
    hasPermissions: Boolean,
    onTest: (DialMethod) -> Unit,
    onGrant: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Bg0).padding(horizontal = 24.dp, vertical = 16.dp)) {
        TopBar("Проверка магнитолы", onBack)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(
                Modifier.weight(1.5f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    if (testGate != null) "«Тест» звонит на «${testGate.name}». Телефон должен быть подключён по Bluetooth."
                    else "Добавьте шлагбаум, чтобы проверить способы звонком.",
                    color = TextMuted, fontSize = 20.sp, lineHeight = 26.sp,
                )
                listOf(DialMethod.FYT, DialMethod.MTC, DialMethod.TELECOM, DialMethod.CALL_INTENT, DialMethod.DIAL_INTENT).forEach { m ->
                    MethodRow(m, probe.available(m), testGate != null) { onTest(m) }
                }
                if (!hasPermissions) {
                    BigButton("Дать разрешения на звонки", onGrant, Modifier.fillMaxWidth(), Icons.Rounded.Key, Surface2, TextMain, height = 80.dp)
                }
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(Surface1).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.weight(1f).aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(16.dp)).background(Color.White).padding(10.dp),
                ) {
                    QrCode(report, Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Не звонит? Наведите камеру телефона на код и пришлите текст разработчику.",
                    color = TextMuted, fontSize = 18.sp, lineHeight = 24.sp, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MethodRow(method: DialMethod, found: Boolean, canTest: Boolean, onTest: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(24.dp)).background(Surface1).padding(start = 20.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(if (found) Accent else Outline))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(method.title, color = TextMain, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (found) "Найден · ${method.hint}" else "Не найден · ${method.hint}",
                color = TextMuted, fontSize = 16.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        BigButton(
            "Тест", onTest, Modifier.width(132.dp),
            container = if (found) Accent else Surface2, content = if (found) OnAccent else TextMain,
            height = 80.dp, enabled = canTest,
        )
    }
}

@Composable
fun QrCode(text: String, modifier: Modifier = Modifier) {
    val matrix: BitMatrix? = remember(text) {
        runCatching {
            QRCodeWriter().encode(
                text, BarcodeFormat.QR_CODE, 0, 0,
                mapOf(
                    EncodeHintType.CHARACTER_SET to "UTF-8",
                    EncodeHintType.MARGIN to 0,
                    EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
                ),
            )
        }.getOrNull()
    }
    Canvas(modifier) {
        val m = matrix ?: return@Canvas
        val cell = size.minDimension / m.width
        for (y in 0 until m.height) {
            for (x in 0 until m.width) {
                if (m[x, y]) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
}
