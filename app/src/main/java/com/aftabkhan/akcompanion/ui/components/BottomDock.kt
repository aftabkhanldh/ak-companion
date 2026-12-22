package com.aftabkhan.akcompanion.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

private data class DockEntry(val screen: AkScreen, val label: String, val icon: ImageVector)

private val DOCK_ENTRIES = listOf(
    DockEntry(AkScreen.HUD, "HUD", Icons.Outlined.RadioButtonChecked),
    DockEntry(AkScreen.STUDIO, "STUDIO", Icons.Outlined.AutoAwesomeMosaic),
    DockEntry(AkScreen.COMMAND, "TASKS", Icons.Outlined.Terminal),
    DockEntry(AkScreen.VAULT, "VAULT", Icons.Outlined.Storage),
    DockEntry(AkScreen.DOSSIER, "DOSSIER", Icons.Outlined.Shield)
)

@Composable
fun BottomDock(
    current: AkScreen,
    onSelect: (AkScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .akGlassPanel(cornerRadius = 999.dp, elevated = true)
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DOCK_ENTRIES.forEach { entry ->
            val selected = current == entry.screen
            val shape = RoundedCornerShape(999.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(shape)
                    .then(
                        if (selected) {
                            Modifier
                                .background(palette.accent.copy(alpha = 0.13f))
                                .border(1.dp, palette.accent.copy(alpha = 0.28f), shape)
                        } else Modifier
                    )
                    .clickable { onSelect(entry.screen) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = entry.label,
                    tint = if (selected) palette.accent else palette.textMuted,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = entry.label,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    letterSpacing = 0.8.sp,
                    color = if (selected) palette.accent else palette.textMuted
                )
            }
        }
    }
}
