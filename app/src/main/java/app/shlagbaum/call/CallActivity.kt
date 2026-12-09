package app.shlagbaum.call

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import app.shlagbaum.MainActivity
import app.shlagbaum.data.AppSettings
import app.shlagbaum.data.Gate
import app.shlagbaum.data.GateRepository
import app.shlagbaum.ui.CardShape
import app.shlagbaum.ui.GateCardBody
import app.shlagbaum.ui.ShlagbaumTheme
import app.shlagbaum.ui.TextMain
import app.shlagbaum.ui.TextMuted
import app.shlagbaum.ui.holdDuration
import app.shlagbaum.ui.holdToCall
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Звонок из виджета или ярлыка без открытия приложения.
 * Если включено «Открывать удержанием», сначала показывает карточку, которую надо удерживать заданное время.
 */
class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent?.data?.lastPathSegment
        val repo = GateRepository.get(this)
        lifecycleScope.launch {
            val gate = repo.gates.first().firstOrNull { it.id == id }
            val settings = repo.settings.first()
            when {
                gate == null -> { toast("Шлагбаум не найден"); finish() }
                !Caller.hasCallPermission(this@CallActivity) -> {
                    startActivity(Intent(this@CallActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    toast("Разрешите приложению звонить")
                    finish()
                }
                settings.holdToCall -> setContent {
                    ShlagbaumTheme {
                        HoldConfirm(gate, settings.holdMs, onFire = { callAndFinish(gate, settings) }, onDismiss = ::finish)
                    }
                }
                else -> callAndFinish(gate, settings)
            }
        }
    }

    private fun callAndFinish(gate: Gate, settings: AppSettings) {
        if (Caller.call(this, gate, settings)) toast("Открываю «${gate.name}»") else toast("Не удалось позвонить")
        finish()
    }

    private fun toast(text: String) = Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()
}

@Composable
private fun HoldConfirm(gate: Gate, holdMs: Int, onFire: () -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Удерживайте карточку ${holdDuration(holdMs)}",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain,
                textAlign = TextAlign.Center,
            )
            GateCardBody(
                name = gate.name,
                phone = gate.phone,
                icon = gate.icon,
                colorIndex = gate.color,
                sim = gate.sim,
                fill = { progress.value },
                modifier = Modifier
                    .clip(CardShape)
                    .holdToCall(
                        progress = progress,
                        scope = scope,
                        holdMs = holdMs,
                        ignoreEndDp = 0f,
                        onStart = {},
                        onFire = onFire,
                        onTooShort = {},
                    ),
            )
            TextButton(onClick = onDismiss) { Text("Отмена", color = TextMuted) }
        }
    }
}
