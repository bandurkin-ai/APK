package app.shlagbaum.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.shlagbaum.MainActivity
import app.shlagbaum.R
import app.shlagbaum.call.Shortcuts
import app.shlagbaum.data.Gate
import app.shlagbaum.data.GateRepository
import app.shlagbaum.data.Phone
import app.shlagbaum.ui.gateColor
import kotlinx.coroutines.flow.first
import androidx.glance.appwidget.action.actionStartActivity as actionStartIntent

class GatesWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val gates = GateRepository.get(context).gates.first()
        provideContent { Content(context, gates) }
    }

    @Composable
    private fun Content(context: Context, gates: List<Gate>) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF0E1526))
                .cornerRadius(24.dp)
                .padding(10.dp),
        ) {
            Text(
                text = "Шлагбаумы",
                style = TextStyle(color = ColorProvider(Color(0xFF94A3B8)), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.padding(start = 6.dp, bottom = 6.dp),
            )
            if (gates.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Добавьте шлагбаум\nв приложении",
                        style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp),
                    )
                }
            } else {
                LazyColumn {
                    items(gates, itemId = { it.id.hashCode().toLong() }) { gate ->
                        Column {
                            GateRow(context, gate)
                            Spacer(GlanceModifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun GateRow(context: Context, gate: Gate) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(58.dp)
                .background(Color(0xFF1B2540))
                .cornerRadius(18.dp)
                .clickable(actionStartIntent(Shortcuts.callIntent(context, gate)))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier.size(38.dp).background(gateColor(gate.color)).cornerRadius(19.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_barrier),
                    contentDescription = null,
                    modifier = GlanceModifier.size(22.dp),
                    colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
                )
            }
            Spacer(GlanceModifier.width(10.dp))
            Column {
                Text(
                    gate.name,
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 15.sp, fontWeight = FontWeight.Bold),
                )
                Text(
                    Phone.format(gate.phone),
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(Color(0xFF94A3B8)), fontSize = 12.sp),
                )
            }
        }
    }
}

class GatesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GatesWidget()
}
