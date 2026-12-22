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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.ArchitectProfile
import com.aftabkhan.akcompanion.ui.components.AkBatLogo
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

@Composable
fun ArchitectDossierScreen() {
    val palette = akPalette()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 94.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text("ENCRYPTED DOSSIER // 01", fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 2.sp, color = palette.textMuted)
                Text("Architect Profile", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
            }
            Text("VERIFIED", fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.4.sp, color = palette.accent)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(cornerRadius = 22.dp, borderColor = palette.accent.copy(alpha = 0.25f))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CREATOR & SYSTEMS ARCHITECT", fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.4.sp, color = palette.textMuted)
                    Text(ArchitectProfile.NAME, fontSize = 28.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                    Text(ArchitectProfile.IDENTITY, fontSize = 12.sp, color = palette.textSecondary, lineHeight = 17.sp)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent.copy(alpha = 0.11f))
                            .border(1.dp, palette.accent.copy(alpha = 0.36f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            ArchitectProfile.MOTTO,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 2.2.sp,
                            color = palette.accent
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                AkBatLogo(
                    modifier = Modifier
                        .width(92.dp)
                        .height(44.dp)
                )
            }

            SectionLabel("ECOSYSTEM / REAL BUILDS")

            ArchitectProfile.BUILDS.forEachIndexed { idx, build ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(cornerRadius = 14.dp)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("NODE 0${idx + 1}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.6.sp, color = palette.textMuted)
                    Text(build.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                    Text(build.handle, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = palette.accent)
                    build.quote?.let {
                        Text("“$it”", fontSize = 12.sp, fontStyle = FontStyle.Italic, color = palette.textPrimary.copy(alpha = 0.88f))
                    }
                    Text(build.description, fontSize = 12.sp, color = palette.textSecondary, lineHeight = 17.sp)

                    if (build.url != null) {
                        Spacer(Modifier.height(4.dp))
                        AkActionBtn("OPEN ENDPOINT", Modifier.fillMaxWidth(), secondary = true) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(build.url)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        }
                    } else {
                        Text("ACTIVE DEVELOPMENT", fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.4.sp, color = palette.accent)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetaItem("BUILD", "AK Phase 1 / 3")
                MetaItem("PLATFORM", "Android + Web Twin")
                MetaItem("STATUS", "OPERATIONAL", highlight = true)
            }
        }
    }
}

@Composable
private fun MetaItem(label: String, value: String, highlight: Boolean = false) {
    val palette = akPalette()
    Column {
        Text(label, fontFamily = FontFamily.Monospace, fontSize = 8.sp, letterSpacing = 1.4.sp, color = palette.textMuted)
        Text(value, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = if (highlight) palette.ok else palette.textPrimary)
    }
}
