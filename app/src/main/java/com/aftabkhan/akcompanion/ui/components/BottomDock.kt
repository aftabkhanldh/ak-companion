package com.aftabkhan.akcompanion.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akPalette

private data class DockEntry(val screen: AkScreen, val label: String, val icon: ImageVector)

private val DOCK_ENTRIES = listOf(
    DockEntry(AkScreen.HOME, "Home", Icons.Outlined.Home),
    DockEntry(AkScreen.STUDIO, "Studio", Icons.Outlined.AutoAwesomeMosaic),
    DockEntry(AkScreen.TASKS, "Tasks", Icons.Outlined.Terminal),
    DockEntry(AkScreen.VAULT, "Vault", Icons.Outlined.Storage),
    DockEntry(AkScreen.DOSSIER, "Dossier", Icons.Outlined.Shield)
)

/**
 * Solid docked Scaffold bottom navigation bar (#0C1420 surface, crisp top hairline, angled active notch).
 */
@Composable
fun BottomDock(
    current: AkScreen,
    onSelect: (AkScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface)
            .navigationBarsPadding()
    ) {
        // Crisp top hairline border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.85.dp)
                .background(palette.border)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DOCK_ENTRIES.forEach { entry ->
                val selected = current == entry.screen
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(entry.screen) },
                    contentAlignment = Alignment.Center
                ) {
                    // Angled active tab indicator bar at top edge
                    if (selected) {
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth(0.58f)
                                .height(3.dp)
                        ) {
                            val cut = 5f
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, 0f)
                                lineTo(size.width - cut, size.height)
                                lineTo(cut, size.height)
                                close()
                            }
                            drawPath(path, color = palette.accent)
                            drawLine(
                                color = palette.accent.copy(alpha = 0.45f),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1f
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = entry.label,
                            tint = if (selected) palette.accent else palette.textSecondary.copy(alpha = 0.65f),
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = entry.label,
                            fontFamily = OxaniumFont,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.sp,
                            letterSpacing = 0.3.sp,
                            color = if (selected) palette.textPrimary else palette.textSecondary.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
