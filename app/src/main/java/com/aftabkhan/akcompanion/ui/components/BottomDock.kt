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
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akPalette

private data class DockEntry(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val screen: AkScreen?
)

private val DOCK_ENTRIES = listOf(
    DockEntry("home", "Home", Icons.Outlined.Home, AkScreen.HOME),
    DockEntry("studio", "Studio", Icons.Outlined.AutoAwesomeMosaic, AkScreen.STUDIO),
    DockEntry("tasks", "Tasks", Icons.Outlined.CheckBox, AkScreen.TASKS),
    DockEntry("vault", "Vault", Icons.Outlined.Shield, AkScreen.VAULT),
    DockEntry("menu", "Menu", Icons.Outlined.Menu, null)
)

/**
 * Solid docked Scaffold bottom bar (#0A0D14 surface, #263143 top hairline, tungsten-gold active indicator bar).
 */
@Composable
fun BottomDock(
    current: AkScreen,
    isMenuOpen: Boolean,
    onSelectScreen: (AkScreen) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.dockSurface)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.dockHairline)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DOCK_ENTRIES.forEach { entry ->
                val selected = if (entry.screen == null) isMenuOpen else (!isMenuOpen && current == entry.screen)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (entry.screen == null) onOpenMenu() else onSelectScreen(entry.screen)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth(0.56f)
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
                            tint = if (selected) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = entry.label,
                            fontFamily = OxaniumFont,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.sp,
                            letterSpacing = 0.2.sp,
                            color = if (selected) palette.textPrimary else palette.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
