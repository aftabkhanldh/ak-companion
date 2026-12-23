package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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

/**
 * Interim cleaned Memory Vault screen (zero fake seed data, clean English empty state, pending Step 2 timeline redesign).
 */
@Composable
fun MemoryVaultScreen(
    state: AkUiState,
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

    val filtered = remember(state.memories, query, selectedCat) {
        state.memories.filter { m ->
            val catOk = selectedCat == "All" || m.category == selectedCat
            val q = query.trim().lowercase(Locale.ROOT)
            val qOk = q.isEmpty() ||
                m.title.lowercase(Locale.ROOT).contains(q) ||
                m.content.lowercase(Locale.ROOT).contains(q) ||
                m.category.lowercase(Locale.ROOT).contains(q)
            catOk && qOk
        }
    }

    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text("Vault", fontFamily = OxaniumFont, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                Text("Saved context and personal notes.", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary)
            }
            Text("${state.memories.size}", fontFamily = OxaniumFont, fontSize = 13.sp, color = palette.accent)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AkField(query, { query = it }, "Search memories", Modifier.weight(1f))
            AkActionBtn("+ Add", Modifier.width(88.dp)) {
                editingEntity = null
                showEditor = true
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (listOf("All") + MemoryCategories.ALL).forEach { cat ->
                PillButton(cat, selectedCat == cat) { selectedCat = cat }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .akGlassPanel(shape = AkShapes.Panel)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (state.memories.isEmpty()) "No memories saved yet." else "No matching memories found.",
                    fontFamily = Exo2Font,
                    fontSize = 15.sp,
                    color = palette.textSecondary
                )
                AkActionBtn("+ Add Memory", Modifier.width(160.dp)) {
                    editingEntity = null
                    showEditor = true
                }
            }
        } else {
            filtered.forEach { mem ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(
                            shape = AkShapes.Panel,
                            borderColor = if (mem.isPinned) palette.accent else palette.border
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = if (mem.isPinned) "${mem.category} · Pinned" else mem.category,
                        fontFamily = OxaniumFont,
                        fontSize = 12.sp,
                        color = palette.accent
                    )
                    Text(mem.title, fontFamily = OxaniumFont, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                    Text(mem.content, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary, lineHeight = 21.sp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(dateFmt.format(Date(mem.updatedAt)), fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniVaultAction(if (mem.isPinned) "Unpin" else "Pin", mem.isPinned) { onTogglePin(mem.id) }
                            MiniVaultAction("Edit", false) {
                                editingEntity = mem
                                showEditor = true
                            }
                            MiniVaultAction("Delete", false, danger = true) { onDeleteMemory(mem.id) }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MemoryEditorDialog(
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
            .border(0.75.dp, if (highlighted) palette.accent else palette.border, AkShapes.Control)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, fontFamily = OxaniumFont, fontSize = 12.sp, color = tint)
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: MemoryEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean) -> Unit
) {
    val palette = akPalette()
    var category by remember { mutableStateOf(initial?.category ?: MemoryCategories.ALL.first()) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var pinned by remember { mutableStateOf(initial?.isPinned ?: false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel, elevated = true)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (initial == null) "New Memory" else "Edit Memory",
                fontFamily = OxaniumFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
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
                placeholder = { Text("Details", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary) },
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary),
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = AkShapes.Control,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = pinned,
                    onCheckedChange = { pinned = it },
                    colors = CheckboxDefaults.colors(checkedColor = palette.accent, uncheckedColor = palette.textSecondary)
                )
                Text("Pin memory", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary)
            }
            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AkActionBtn("Cancel", Modifier.weight(1f), secondary = true, onClick = onDismiss)
                AkActionBtn("Save", Modifier.weight(1f)) {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSave(category, title, content, pinned)
                    }
                }
            }
        }
    }
}
