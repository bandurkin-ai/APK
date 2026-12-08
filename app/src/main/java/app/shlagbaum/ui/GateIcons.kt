package app.shlagbaum.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import app.shlagbaum.R
import app.shlagbaum.data.GateIconKeys

object GateIcons {
    val keys = GateIconKeys.all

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
