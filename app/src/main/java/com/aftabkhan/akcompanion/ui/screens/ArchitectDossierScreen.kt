package com.aftabkhan.akcompanion.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.R
import com.aftabkhan.akcompanion.core.model.ArchitectBuild
import com.aftabkhan.akcompanion.core.model.ArchitectChapter
import com.aftabkhan.akcompanion.core.model.ArchitectProfile
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akPalette

@Composable
fun ArchitectDossierScreen(
    onBackHome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = akPalette()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var expandedChapter by remember { mutableStateOf<Int?>(null) }
    var showEnglishNazm by remember { mutableStateOf(false) }

    // Shared silky 60fps infinite animation driver for 3D sculpted border trace & breathing rim
    val infinite = rememberInfiniteTransition(label = "dossier_3d_fx")
    val traceAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "border_trace_angle"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rim_glow_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Luxury Dossier Top Bar (Back arrow + AR + RUAK + ARCHITECT DOSSIER badge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackHome, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = palette.textPrimary
                    )
                }
                Spacer(Modifier.width(2.dp))
                Image(
                    painter = painterResource(id = R.drawable.ruak_ar_logo),
                    contentDescription = "RUAK logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "RUAK",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    letterSpacing = 2.4.sp,
                    color = palette.textPrimary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .clip(AkShapes.Control)
                        .background(palette.accent.copy(alpha = 0.12f))
                        .border(1.dp, palette.accent.copy(alpha = 0.62f), AkShapes.Control)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                    Text(
                        "ARCHITECT DOSSIER",
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp,
                        color = palette.accent
                    )
                }
                IconButton(onClick = onOpenDrawer, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textSecondary)
                }
            }
        }

        // A. Hero Portrait inside Sculpted 3D Animated Titanium Frame
        Sculpted3DPortraitFrame(
            traceAngle = traceAngle,
            glowPulse = glowPulse,
            modifier = Modifier.fillMaxWidth()
        )

        // Clean 2-line Architectural Summary right below the hero frame
        Text(
            text = ArchitectProfile.SUMMARY,
            fontFamily = Exo2Font,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // B. The Untold Story — 7 Chapters (3D Beveled Animated Timeline)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "THE UNTOLD STORY — 7 CHAPTERS",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp,
                    color = palette.textPrimary
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accent.copy(alpha = 0.78f), Color.Transparent)
                            )
                        )
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                ArchitectProfile.CHAPTERS.forEachIndexed { idx, chapter ->
                    val isExpanded = expandedChapter == chapter.number
                    val isLast = idx == ArchitectProfile.CHAPTERS.lastIndex
                    TimelineChapterRow(
                        chapter = chapter,
                        isExpanded = isExpanded,
                        isLast = isLast,
                        traceAngle = traceAngle,
                        glowPulse = glowPulse,
                        onToggle = {
                            expandedChapter = if (isExpanded) null else chapter.number
                        }
                    )
                }
            }
        }

        // C. Signature Nazm Blockquote Card (3D Chamfered + Original/English Toggle + Copy)
        NazmCard(
            showEnglish = showEnglishNazm,
            traceAngle = traceAngle,
            glowPulse = glowPulse,
            onToggleLang = { showEnglishNazm = !showEnglishNazm },
            onCopy = {
                val txt = if (showEnglishNazm) ArchitectProfile.NAZM_ENGLISH else ArchitectProfile.NAZM_ORIGINAL
                clipboard.setText(AnnotatedString(txt))
                onShowToast("Nazm copied")
            }
        )

        // D. Digital Ecosystem (Clickable 3D Ceramic Project Cards)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "DIGITAL ECOSYSTEM",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp,
                    color = palette.textPrimary
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accent.copy(alpha = 0.78f), Color.Transparent)
                            )
                        )
                )
            }

            ArchitectProfile.BUILDS.forEach { build ->
                EcosystemCard(
                    build = build,
                    onOpen = { url ->
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }.onFailure { onShowToast("Could not open link") }
                    }
                )
            }
        }
    }
}

@Composable
private fun Sculpted3DPortraitFrame(
    traceAngle: Float,
    glowPulse: Float,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    val outerCut = CutCornerShape(22.dp)
    val innerCut = CutCornerShape(14.dp)

    Box(modifier = modifier) {
        // Multi-tiered brushed titanium sculpted housing + 60fps dual-energy perimeter sweep
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.84f)
        ) {
            val w = size.width
            val h = size.height
            val cOuter = 24.dp.toPx()
            val cInner = 16.dp.toPx()
            val pad = 10.dp.toPx()

            fun octPath(l: Float, t: Float, r: Float, b: Float, cut: Float): Path = Path().apply {
                moveTo(l + cut, t)
                lineTo(r - cut, t)
                lineTo(r, t + cut)
                lineTo(r, b - cut)
                lineTo(r - cut, b)
                lineTo(l + cut, b)
                lineTo(l, b - cut)
                lineTo(l, t + cut)
                close()
            }

            val outer = octPath(0f, 0f, w, h, cOuter)
            val recessed = octPath(pad, pad, w - pad, h - pad, cInner)

            // Outer brushed dark-titanium chassis gradient
            drawPath(
                path = outer,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF434E5E),
                        Color(0xFF1A202B),
                        Color(0xFF2B3442),
                        Color(0xFF12161E),
                        Color(0xFF3E4857)
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            // Outer machined bevel hairline
            drawPath(outer, Color(0xFF708096).copy(alpha = 0.55f), style = Stroke(1.3.dp.toPx()))

            // Precision corner micro-notches / vent slots along top & bottom rails
            val notchColor = Color(0xFF0A0D12)
            val notchHighlight = Color(0xFF6B7B92).copy(alpha = 0.5f)
            for (k in 0..2) {
                val xTop = cOuter + 18.dp.toPx() + k * 9.dp.toPx()
                drawLine(notchColor, Offset(xTop, 3.dp.toPx()), Offset(xTop - 4.dp.toPx(), 8.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                drawLine(notchHighlight, Offset(xTop + 1.dp.toPx(), 3.5.dp.toPx()), Offset(xTop - 3.dp.toPx(), 8.dp.toPx()), 0.8.dp.toPx())

                val xRight = w - cOuter - 18.dp.toPx() - k * 9.dp.toPx()
                drawLine(notchColor, Offset(xRight, 3.dp.toPx()), Offset(xRight + 4.dp.toPx(), 8.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                drawLine(notchColor, Offset(xTop, h - 3.dp.toPx()), Offset(xTop - 4.dp.toPx(), h - 8.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                drawLine(notchColor, Offset(xRight, h - 3.dp.toPx()), Offset(xRight + 4.dp.toPx(), h - 8.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
            }

            // Corner diagonal chamfer brackets
            val brLen = 14.dp.toPx()
            val brStroke = 2.4.dp.toPx()
            drawLine(palette.accent.copy(alpha = 0.45f), Offset(4.dp.toPx(), cOuter), Offset(cOuter, 4.dp.toPx()), brStroke, StrokeCap.Round)
            drawLine(palette.accent.copy(alpha = 0.45f), Offset(w - cOuter, 4.dp.toPx()), Offset(w - 4.dp.toPx(), cOuter), brStroke, StrokeCap.Round)
            drawLine(palette.accent.copy(alpha = 0.45f), Offset(4.dp.toPx(), h - cOuter), Offset(cOuter, h - 4.dp.toPx()), brStroke, StrokeCap.Round)
            drawLine(palette.accent.copy(alpha = 0.45f), Offset(w - cOuter, h - 4.dp.toPx()), Offset(w - 4.dp.toPx(), h - cOuter), brStroke, StrokeCap.Round)
            // Side precision ticks
            drawLine(notchHighlight, Offset(4.dp.toPx(), h * 0.25f), Offset(4.dp.toPx(), h * 0.25f + brLen), 1.4.dp.toPx())
            drawLine(notchHighlight, Offset(w - 4.dp.toPx(), h * 0.25f), Offset(w - 4.dp.toPx(), h * 0.25f + brLen), 1.4.dp.toPx())

            // Recessed dark groove
            drawPath(recessed, Color(0xFF06080B))

            // Breathing inner tungsten-gold ambient rim glow
            drawPath(
                path = recessed,
                color = palette.accent.copy(alpha = glowPulse * 0.45f),
                style = Stroke(width = 7.dp.toPx(), join = StrokeJoin.Miter)
            )

            // LIVE 60FPS DUAL-ENERGY PERIMETER LIGHT TRACE (Tungsten-gold + opposing ice-cyan glint)
            clipPath(outer) {
                rotate(degrees = traceAngle, pivot = Offset(w / 2f, h / 2f)) {
                    scale(scaleX = 1.6f, scaleY = 1.6f, pivot = Offset(w / 2f, h / 2f)) {
                        drawRect(
                            brush = Brush.sweepGradient(
                                0.00f to Color.Transparent,
                                0.06f to palette.accent,
                                0.14f to Color(0xFFFFF1D0),
                                0.20f to palette.accent.copy(alpha = 0.35f),
                                0.30f to Color.Transparent,
                                0.52f to Color.Transparent,
                                0.58f to palette.accentSecondary.copy(alpha = 0.90f),
                                0.64f to Color.White.copy(alpha = 0.72f),
                                0.70f to Color.Transparent,
                                1.00f to Color.Transparent,
                                center = Offset(w / 2f, h / 2f)
                            )
                        )
                    }
                }
            }

            // Inner frame solid titanium wall carving the portrait well back out
            val innerWell = octPath(pad + 2.5.dp.toPx(), pad + 2.5.dp.toPx(), w - pad - 2.5.dp.toPx(), h - pad - 2.5.dp.toPx(), cInner - 2.dp.toPx())
            drawPath(innerWell, Color(0xFF05070A))
            drawPath(
                path = recessed,
                color = palette.accent.copy(alpha = glowPulse),
                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Miter)
            )
        }

        // Portrait well content cleanly clipped inside recessed bevel
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(12.5.dp)
                .clip(innerCut)
        ) {
            Image(
                painter = painterResource(id = R.drawable.architect_portrait),
                contentDescription = "Aftab Khan portrait",
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle corner recessed shadow framing portrait depth
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.36f)),
                            radius = 650f
                        )
                    )
            )

            // Seamless deep obsidian bottom vignette melting portrait into identity base
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.50f)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color(0xCC06090E),
                                Color(0xFA05070A)
                            )
                        )
                    )
            )

            // Identity Overlay at Portrait Base
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = ArchitectProfile.NAME,
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    letterSpacing = 1.6.sp,
                    color = palette.textPrimary
                )
                Text(
                    text = ArchitectProfile.SUBTITLE,
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.0.sp,
                    color = palette.accent
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArchitectProfile.CREDENTIAL_PILLS.forEach { pill ->
                        Box(
                            modifier = Modifier
                                .clip(CutCornerShape(6.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF252E3C), Color(0xFF10151E))
                                    )
                                )
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(palette.accent.copy(alpha = 0.72f), palette.border)
                                    ),
                                    CutCornerShape(6.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = pill,
                                fontFamily = OxaniumFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                letterSpacing = 0.4.sp,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Subtle crisp corner bevel glint overlay outside
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(0.75.dp, Color.White.copy(alpha = 0.06f), outerCut)
        )
    }
}

@Composable
private fun TimelineChapterRow(
    chapter: ArchitectChapter,
    isExpanded: Boolean,
    isLast: Boolean,
    traceAngle: Float,
    glowPulse: Float,
    onToggle: () -> Unit
) {
    val palette = akPalette()
    val cardShape = CutCornerShape(10.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Vertical glowing timeline rail + circular luminous milestone node
        Column(
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(22.dp)
                    .background(palette.accent.copy(alpha = 0.55f))
            )
            Box(
                modifier = Modifier
                    .size(if (isExpanded) 16.dp else 13.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = if (isExpanded) glowPulse * 0.45f else 0.18f))
                    .border(
                        1.2.dp,
                        palette.accent.copy(alpha = if (isExpanded) 1f else 0.65f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.accent.copy(alpha = 0.60f), palette.accent.copy(alpha = 0.25f))
                            )
                        )
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // 3D Machined Ceramic Chamfered Chapter Card with Active Sweep Border
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 12.dp)
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.chipFill, palette.surface)
                    )
                )
                .border(
                    width = if (isExpanded) 1.5.dp else 1.dp,
                    brush = if (isExpanded) {
                        Brush.sweepGradient(
                            0.0f to palette.accent.copy(alpha = 0.35f),
                            ((traceAngle / 360f) * 0.7f + 0.05f).coerceIn(0f, 0.9f) to Color(0xFFFFF0CE),
                            0.95f to palette.accent
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(palette.border, palette.accent.copy(alpha = 0.26f))
                        )
                    },
                    shape = cardShape
                )
                .clickable { onToggle() }
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        chapter.eraTag,
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp,
                        color = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = if (isExpanded) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    chapter.title,
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = palette.textPrimary
                )
                Text(
                    chapter.preview,
                    fontFamily = Exo2Font,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = palette.textSecondary
                )
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(160)) + shrinkVertically()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .height(1.dp)
                                .background(palette.accent.copy(alpha = 0.30f))
                        )
                        Text(
                            chapter.body,
                            fontFamily = Exo2Font,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NazmCard(
    showEnglish: Boolean,
    traceAngle: Float,
    glowPulse: Float,
    onToggleLang: () -> Unit,
    onCopy: () -> Unit
) {
    val palette = akPalette()
    val shape = CutCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF141923), Color(0xFF0A0D13)))
            )
            .border(
                width = 1.2.dp,
                brush = Brush.sweepGradient(
                    0.0f to palette.accent.copy(alpha = 0.25f),
                    ((traceAngle / 360f) * 0.65f + 0.1f).coerceIn(0f, 0.9f) to palette.accent.copy(alpha = glowPulse + 0.2f),
                    1.0f to palette.accent.copy(alpha = 0.25f)
                ),
                shape = shape
            )
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "SIGNATURE NAZM",
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 1.4.sp,
                color = palette.accent
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(AkShapes.Control)
                        .background(palette.chipFill)
                        .border(1.dp, palette.accent.copy(alpha = 0.45f), AkShapes.Control)
                        .clickable { onToggleLang() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        if (showEnglish) "Original" else "English",
                        fontFamily = OxaniumFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(AkShapes.Control)
                        .background(palette.chipFill)
                        .border(1.dp, palette.border, AkShapes.Control)
                        .clickable { onCopy() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", tint = palette.accent, modifier = Modifier.size(13.dp))
                        Text("Copy", fontFamily = OxaniumFont, fontSize = 11.sp, color = palette.textPrimary)
                    }
                }
            }
        }

        Text(
            text = if (showEnglish) "“${ArchitectProfile.NAZM_ENGLISH}”" else "“${ArchitectProfile.NAZM_ORIGINAL}”",
            fontFamily = Exo2Font,
            fontSize = 15.sp,
            fontStyle = FontStyle.Italic,
            lineHeight = 23.sp,
            color = palette.textPrimary
        )

        Text(
            text = ArchitectProfile.MOTTO,
            fontFamily = OxaniumFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            letterSpacing = 2.sp,
            color = palette.accent
        )
    }
}

@Composable
private fun EcosystemCard(
    build: ArchitectBuild,
    onOpen: (String) -> Unit
) {
    val palette = akPalette()
    val shape = CutCornerShape(10.dp)
    val clickable = build.url != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.chipFill, palette.surface)))
            .border(1.dp, if (clickable) palette.accent.copy(alpha = 0.42f) else palette.border, shape)
            .then(if (clickable) Modifier.clickable { onOpen(build.url!!) } else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                build.name,
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = palette.textPrimary
            )
            if (clickable) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = "Open", tint = palette.accent, modifier = Modifier.size(17.dp))
            } else {
                Text("ACTIVE", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = palette.accent)
            }
        }
        Text(build.handle, fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.accent)
        build.quote?.let {
            Text("“$it”", fontFamily = Exo2Font, fontSize = 14.sp, fontStyle = FontStyle.Italic, color = palette.textPrimary)
        }
        Text(build.description, fontFamily = Exo2Font, fontSize = 14.5.sp, lineHeight = 20.sp, color = palette.textSecondary)
    }
}
