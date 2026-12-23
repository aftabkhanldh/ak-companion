package com.aftabkhan.akcompanion.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Chamfered angled-corner sci-fi panel geometry replacing generic rounded SaaS boxes.
 */
class ChamferedShape(
    private val topStart: Dp = 10.dp,
    private val topEnd: Dp = 10.dp,
    private val bottomEnd: Dp = 10.dp,
    private val bottomStart: Dp = 10.dp
) : Shape {

    constructor(all: Dp) : this(all, all, all, all)

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val maxCut = minOf(size.width, size.height) * 0.45f
        val ts = with(density) { topStart.toPx() }.coerceAtMost(maxCut)
        val te = with(density) { topEnd.toPx() }.coerceAtMost(maxCut)
        val be = with(density) { bottomEnd.toPx() }.coerceAtMost(maxCut)
        val bs = with(density) { bottomStart.toPx() }.coerceAtMost(maxCut)

        val path = Path().apply {
            moveTo(ts, 0f)
            lineTo(size.width - te, 0f)
            lineTo(size.width, te)
            lineTo(size.width, size.height - be)
            lineTo(size.width - be, size.height)
            lineTo(bs, size.height)
            lineTo(0f, size.height - bs)
            lineTo(0f, ts)
            close()
        }
        return Outline.Generic(path)
    }
}

object AkShapes {
    val Panel = ChamferedShape(topStart = 12.dp, topEnd = 4.dp, bottomEnd = 12.dp, bottomStart = 4.dp)
    val Tile = ChamferedShape(10.dp)
    val Bar = ChamferedShape(topStart = 8.dp, topEnd = 8.dp, bottomEnd = 8.dp, bottomStart = 8.dp)
    val Control = ChamferedShape(topStart = 9.dp, topEnd = 3.dp, bottomEnd = 9.dp, bottomStart = 3.dp)
    val Octagon = ChamferedShape(18.dp)
    val Sheet = ChamferedShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
}
