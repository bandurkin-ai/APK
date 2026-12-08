package app.shlagbaum.auto.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shlagbaum.auto.R

object GateIcons {
    @Composable
    fun painter(key: String): Painter = when (key) {
        "car" -> rememberVectorPainter(Icons.Rounded.DirectionsCar)
        "parking" -> rememberVectorPainter(Icons.Rounded.LocalParking)
        "home" -> rememberVectorPainter(Icons.Rounded.Home)
        "building" -> rememberVectorPainter(Icons.Rounded.Apartment)
        "office" -> rememberVectorPainter(Icons.Rounded.Business)
        "city" -> rememberVectorPainter(Icons.Rounded.LocationCity)
        "truck" -> rememberVectorPainter(Icons.Rounded.LocalShipping)
        "star" -> rememberVectorPainter(Icons.Rounded.Star)
        else -> painterResource(R.drawable.ic_barrier)
    }
}

/** Нажимаемая поверхность с «пружинкой»: основа всех крупных кнопок. */
@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    corner: Dp = 28.dp,
    container: Color = Surface2,
    outline: Color = Color.Transparent,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .clip(shape)
            .background(container)
            .border(2.dp, outline, shape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = enabled, onClick = onClick),
        contentAlignment = contentAlignment,
    ) { content() }
}

/** Главная кнопка действия: высокая, с крупной подписью. */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    container: Color = Accent,
    content: Color = OnAccent,
    height: Dp = 104.dp,
    enabled: Boolean = true,
) {
    Pressable(onClick, modifier.height(height), enabled = enabled, corner = 30.dp, container = container) {
        Row(
            Modifier.padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(height * 0.4f))
                Spacer(Modifier.width(16.dp))
            }
            Text(
                text,
                color = content,
                fontSize = if (height >= 100.dp) 30.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SquareButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    container: Color = Surface2,
    tint: Color = TextMain,
    enabled: Boolean = true,
) {
    Pressable(onClick, modifier.size(size), enabled = enabled, container = container) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SquareButton(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", onBack, size = 88.dp)
        Spacer(Modifier.width(24.dp))
        Text(
            title,
            color = TextMain,
            fontSize = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}
