package com.aftabkhan.akcompanion.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.ArchitectProfile
import com.aftabkhan.akcompanion.ui.components.AkLogo
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

/**
 * Interim cleaned Dossier screen using non-bat AkLogo and verified Aftab Khan profile (pending Step 2 redesign).
 */
@Composable
fun ArchitectDossierScreen() {
    val palette = akPalette()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Dossier", fontFamily = OxaniumFont, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel, borderColor = palette.border)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(ArchitectProfile.NAME, fontFamily = OxaniumFont, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    Text(ArchitectProfile.IDENTITY, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary, lineHeight = 21.sp)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(AkShapes.Control)
                            .background(palette.accent.copy(alpha = 0.12f))
                            .border(0.85.dp, palette.accent.copy(alpha = 0.45f), AkShapes.Control)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            ArchitectProfile.MOTTO,
                            fontFamily = OxaniumFont,
                            fontSize = 12.sp,
                            letterSpacing = 1.6.sp,
                            color = palette.accent
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                AkLogo(modifier = Modifier.size(60.dp))
            }

            SectionLabel("Projects")

            ArchitectProfile.BUILDS.forEach { build ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(shape = AkShapes.Tile)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(build.name, fontFamily = OxaniumFont, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                    Text(build.handle, fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.accent)
                    build.quote?.let {
                        Text("“$it”", fontFamily = Exo2Font, fontSize = 15.sp, fontStyle = FontStyle.Italic, color = palette.textPrimary)
                    }
                    Text(build.description, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary, lineHeight = 21.sp)

                    if (build.url != null) {
                        Spacer(Modifier.height(4.dp))
                        AkActionBtn("Open", Modifier.fillMaxWidth(), secondary = true) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(build.url)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        }
                    } else {
                        Text("In development", fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.accent)
                    }
                }
            }
        }
    }
}
