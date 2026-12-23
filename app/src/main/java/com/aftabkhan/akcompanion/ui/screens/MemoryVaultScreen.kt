package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import com.aftabkhan.akcompanion.core.model.MemoryCategories
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryVaultScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onUnlockVault: () -> Unit,
    onAddMemory: (String, String, String, Boolean) -> Unit,
    onUpdateMemory: (MemoryEntity, String, String, String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onTogglePin: (String) -> Unit
) {
    val palette = akPalette()
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("All") }
    var showEditor by remember { mutableStateOf(false) }
    var editingEntity by remember { mutableStateOf<MemoryEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<MemoryEntity?>(null) }

    val locked = state.settings.biometricVaultLock && !state.vaultUnlocked

    val filtered = remember(state.memories, query, selectedCat) {
        state.memories.filter { m ->
            val normCat = MemoryCategories.normalize(m.category)
            val catOk = selectedCat == "All" || normCat == selectedCat
            val q = query.trim().lowercase(Locale.ROOT)
            val qOk = q.isEmpty() ||
                m.title.lowercase(Locale.ROOT).contains(q) ||
                m.content.lowercase(Locale.ROOT).contains(q) ||
                normCat.lowercase(Locale.ROOT).contains(q)
            catOk && qOk
        }.sortedWith(compareByDescending<MemoryEntity> { it.isPinned }.thenByDescending { it.updatedAt })
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenDrawer, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textPrimary)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    "MEMORY VAULT",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    letterSpacing = 2.2.sp,
                    color = palette.textPrimary
                )
            }
            if (!locked && state.memories.isNotEmpty()) {
                Text(
                    "${state.memories.size}",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = palette.accent,
                    modifier = Modifier
                        .clip(AkShapes.Control)
                        .background(palette.accent.copy(alpha = 0.14f))
                        .border(1.dp, palette.accent.copy(alpha = 0.45f), AkShapes.Control)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (locked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(shape = AkShapes.Panel, borderColor = palette.accent.copy(alpha = 0.55f))
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(34.dp))
                    Text("Vault Locked", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = palette.textPrimary)
                    Text(
                        "Authenticate to view or edit saved memories.",
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(AkShapes.Button)
                            .background(palette.accent)
                            .clickable { onUnlockVault() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("UNLOCK VAULT", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 1.6.sp, color = palette.voidBg)
                    }
                }
            }
            return@Column
        }

        // Top Control Strip: Search + + NEW CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AkField(query, { query = it }, "Search memories...", Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(52.dp)
                    .clip(AkShapes.Control)
                    .background(palette.accent)
                    .clickable {
                        editingEntity = null
                        showEditor = true
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "+ NEW",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp,
                    color = palette.voidBg
                )
            }
        }

        // Compact Horizontal Category Filter Chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            (listOf("All") + MemoryCategories.ALL).forEach { cat ->
                PillButton(cat, selectedCat == cat) { selectedCat = cat }
            }
        }

        // Chronological 3D Beveled Timeline Content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                        .akGlassPanel(shape = AkShapes.Panel)
                        .padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (state.memories.isEmpty()) {
                            "Your Memory Vault is empty. Save facts, preferences, or notes so RUAK remembers them across conversations."
                        } else {
                            "No matching memories found."
                        },
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .clip(AkShapes.Button)
                            .background(palette.accent)
                            .clickable {
                                editingEntity = null
                                showEditor = true
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            if (state.memories.isEmpty()) "+ Add First Memory" else "+ New Memory",
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            letterSpacing = 0.8.sp,
                            color = palette.voidBg
                        )
                    }
                }
            } else {
                filtered.forEachIndexed { idx, mem ->
                    val isLast = idx == filtered.lastIndex
                    val normCat = MemoryCategories.normalize(mem.category)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // Left timeline rail + glowing node
                        Column(
                            modifier = Modifier
                                .width(22.dp)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .height(20.dp)
                                    .background(if (mem.isPinned) palette.accent.copy(alpha = 0.7f) else palette.border)
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (mem.isPinned) 13.dp else 10.dp)
                                    .clip(CircleShape)
                                    .background((if (mem.isPinned) palette.accent else palette.accentSecondary).copy(alpha = 0.25f))
                                    .border(1.dp, if (mem.isPinned) palette.accent else palette.accentSecondary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (mem.isPinned) palette.accent else palette.accentSecondary)
                                )
                            }
                            if (!isLast) {
                                Box(
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .weight(1f)
                                        .background(palette.border)
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        // 3D Beveled Memory Card
                        val cardShape = CutCornerShape(10.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = if (isLast) 8.dp else 12.dp)
                                .clip(cardShape)
                                .background(Brush.verticalGradient(listOf(palette.chipFill, palette.surface)))
                                .border(
                                    width = if (mem.isPinned) 1.3.dp else 1.dp,
                                    color = if (mem.isPinned) palette.accent.copy(alpha = 0.85f) else palette.border,
                                    shape = cardShape
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        normCat.uppercase(Locale.ROOT),
                                        fontFamily = OxaniumFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        letterSpacing = 0.9.sp,
                                        color = if (mem.isPinned) palette.accent else palette.accentSecondary
                                    )
                                    if (mem.isPinned) {
                                        Icon(Icons.Outlined.PushPin, contentDescription = "Pinned", tint = palette.accent, modifier = Modifier.size(13.dp))
                                    }
                                }
                                Text(
                                    dateFmt.format(Date(mem.updatedAt)),
                                    fontFamily = OxaniumFont,
                                    fontSize = 11.sp,
                                    color = palette.textSecondary
                                )
                            }

                            Text(
                                mem.title,
                                fontFamily = OxaniumFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                mem.content,
                                fontFamily = Exo2Font,
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                                color = palette.textSecondary
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniVaultAction(if (mem.isPinned) "Unpin" else "Pin", mem.isPinned) { onTogglePin(mem.id) }
                                MiniVaultAction("Edit", false) {
                                    editingEntity = mem
                                    showEditor = true
                                }
                                MiniVaultAction("Delete", false, danger = true) { pendingDelete = mem }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Memory ModalBottomSheet
    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = sheetState,
            shape = AkShapes.Sheet,
            containerColor = palette.ambientBg,
            contentColor = palette.textPrimary,
            dragHandle = {
                Box(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp).width(42.dp).height(3.dp).background(palette.border))
            }
        ) {
            MemoryEditorSheetBody(
                initial = editingEntity,
                onDismiss = { showEditor = false },
                onSave = { cat, title, content, pinned ->
                    val cur = editingEntity
                    if (cur == null) onAddMemory(cat, title, content, pinned)
                    else onUpdateMemory(cur, cat, title, content, pinned)
                    showEditor = false
                }
            )
        }
    }

    // Delete Confirmation Dialog
    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = palette.ambientBg,
            title = { Text("Delete Memory", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, color = palette.textPrimary) },
            text = {
                Text(
                    "Remove \"${target.title}\" permanently from your Vault?",
                    fontFamily = Exo2Font,
                    fontSize = 15.sp,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteMemory(target.id)
                    pendingDelete = null
                }) {
                    Text("Delete", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", fontFamily = OxaniumFont, color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun MiniVaultAction(label: String, highlighted: Boolean, danger: Boolean = false, onClick: () -> Unit) {
    val palette = akPalette()
    val tint = when {
        danger -> palette.danger
        highlighted -> palette.accent
        else -> palette.textSecondary
    }
    Box(
        modifier = Modifier
            .clip(AkShapes.Control)
            .border(0.9.dp, if (highlighted) palette.accent else if (danger) palette.danger.copy(alpha = 0.4f) else palette.border, AkShapes.Control)
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(label, fontFamily = OxaniumFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = tint)
    }
}

@Composable
private fun MemoryEditorSheetBody(
    initial: MemoryEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean) -> Unit
) {
    val palette = akPalette()
    var category by remember { mutableStateOf(initial?.let { MemoryCategories.normalize(it.category) } ?: MemoryCategories.ALL.first()) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var pinned by remember { mutableStateOf(initial?.isPinned ?: false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (initial == null) "New Memory" else "Edit Memory",
            fontFamily = OxaniumFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            color = palette.textPrimary
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MemoryCategories.ALL.forEach { cat ->
                PillButton(cat, category == cat) { category = cat }
            }
        }
        AkField(title, { title = it }, "Title", Modifier.fillMaxWidth())
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            placeholder = { Text("Details RUAK should remember", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary) },
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary),
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
            shape = AkShapes.Control,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                cursorColor = palette.accent
            )
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { pinned = !pinned }) {
            Checkbox(
                checked = pinned,
                onCheckedChange = { pinned = it },
                colors = CheckboxDefaults.colors(checkedColor = palette.accent, uncheckedColor = palette.textSecondary)
            )
            Text("Pin memory for priority recall", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AkActionBtn("Cancel", Modifier.weight(1f), secondary = true, onClick = onDismiss)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(AkShapes.Control)
                    .background(palette.accent)
                    .clickable {
                        if (title.isNotBlank() && content.isNotBlank()) {
                            onSave(category, title, content, pinned)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Save", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = palette.voidBg)
            }
        }
    }
}
