package com.aftabkhan.akcompanion.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.R
import com.aftabkhan.akcompanion.core.model.AkRoute
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akPalette

private fun iconForRoute(route: AkRoute): ImageVector = when (route) {
    AkRoute.HOME_HUD -> Icons.Outlined.Home
    AkRoute.MORPH_LAB -> Icons.Outlined.AutoAwesomeMosaic
    AkRoute.ENVIRONMENTS -> Icons.Outlined.Palette
    AkRoute.VOICE_LAB -> Icons.Outlined.GraphicEq
    AkRoute.TASK_TOOLS -> Icons.Outlined.CheckBox
    AkRoute.NOTES_CHECKLISTS -> Icons.Outlined.NoteAlt
    AkRoute.ROUTINES -> Icons.Outlined.Schedule
    AkRoute.MEMORY_VAULT -> Icons.Outlined.Shield
    AkRoute.CONVERSATION_HISTORY -> Icons.Outlined.History
    AkRoute.AI_ENGINE_SETUP -> Icons.Outlined.Key
    AkRoute.PERMISSIONS -> Icons.Outlined.Security
    AkRoute.BACKGROUND_OVERLAY -> Icons.Outlined.Layers
    AkRoute.PREFERENCES -> Icons.Outlined.Tune
    AkRoute.DEVELOPER_DOSSIER -> Icons.Outlined.Person
}

@Composable
fun RuakDrawerSheet(
    currentRoute: AkRoute,
    onSelectRoute: (AkRoute) -> Unit,
    onReplayIntro: () -> Unit
) {
    val palette = akPalette()
    val categories = listOf(
        "COMPANION",
        "UTILITIES",
        "MEMORY & INTELLIGENCE",
        "SYSTEM"
    )

    ModalDrawerSheet(
        drawerContainerColor = palette.ambientBg,
        drawerContentColor = palette.textPrimary,
        drawerShape = AkShapes.Sheet,
        modifier = Modifier
            .width(304.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Drawer Header with exact AR logo + RUAK
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ruak_ar_logo),
                    contentDescription = "RUAK logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp)
                )
                Column {
                    Text(
                        text = "RUAK",
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        letterSpacing = 4.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "AI COMPANION",
                        fontFamily = OxaniumFont,
                        fontSize = 12.sp,
                        letterSpacing = 1.6.sp,
                        color = palette.textSecondary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.border)
            )

            categories.forEach { category ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = category,
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.6.sp,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    AkRoute.entries.filter { it.category == category }.forEach { route ->
                        val active = currentRoute == route
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AkShapes.Control)
                                .background(if (active) palette.chipFill else Color.Transparent)
                                .then(
                                    if (active) Modifier.border(1.dp, palette.accent.copy(alpha = 0.5f), AkShapes.Control)
                                    else Modifier
                                )
                                .clickable { onSelectRoute(route) }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = iconForRoute(route),
                                contentDescription = null,
                                tint = if (active) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = route.label,
                                fontFamily = Exo2Font,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                fontSize = 15.sp,
                                color = if (active) palette.textPrimary else palette.textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.border)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AkShapes.Control)
                    .clickable { onReplayIntro() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Replay,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Replay Intro",
                    fontFamily = Exo2Font,
                    fontSize = 15.sp,
                    color = palette.textSecondary
                )
            }
        }
    }
}
