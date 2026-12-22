package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import com.aftabkhan.akcompanion.core.model.MemoryCategories
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var selectedCat by remember { mutableStateOf("ALL") }
    var showEditor by remember { mutableStateOf(false) }
    var editingEntity by remember { mutableStateOf<MemoryEntity?>(null) }

    val filtered = remember(state.memories, query, selectedCat) {
        state.memories.filter { m ->
            val catOk = selectedCat == "ALL" || m.category == selectedCat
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
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 94.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text("LOCAL FIRST • SYNC-READY SCHEMA", fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.6.sp, color = palette.textMuted)
                Text("Memory Vault", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
            }
            Text("${filtered.size} / ${state.memories.size}", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = palette.accent)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AkField(query, { query = it }, "Search memories...", Modifier.weight(1f))
            AkActionBtn("+ NEW", Modifier.width(84.dp)) {
                editingEntity = null
                showEditor = true
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (listOf("ALL") + MemoryCategories.ALL).forEach { cat ->
                PillButton(cat, selectedCat == cat) { selectedCat = cat }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .akGlassPanel(cornerRadius = 16.dp)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Koi memory match nahi hua.", color = palette.textMuted, fontSize = 13.sp)
            }
        } else {
            filtered.forEach { mem ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(
                            cornerRadius = 16.dp,
                            borderColor = if (mem.isPinned) palette.accent.copy(alpha = 0.48f) else palette.hairline
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = mem.category.uppercase(Locale.ROOT) + if (mem.isPinned) " • PINNED" else "",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.accent
                    )
                    Text(mem.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                    Text(mem.content, fontSize = 12.5.sp, color = palette.textSecondary, lineHeight = 18.sp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LOCAL • ${dateFmt.format(Date(mem.updatedAt))}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = palette.textMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniVaultAction(if (mem.isPinned) "Unpin" else "Pin", mem.isPinned) { onTogglePin(mem.id) }
                            MiniVaultAction("Edit", false) {
                                editingEntity = mem
                                showEditor = true
                            }
                            MiniVaultAction("Del", false, danger = true) { onDeleteMemory(mem.id) }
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
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, if (highlighted) palette.accent.copy(alpha = 0.4f) else palette.hairline, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(label, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = tint)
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
                .akGlassPanel(cornerRadius = 20.dp, elevated = true)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (initial == null) "NEW MEMORY" else "EDIT MEMORY",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.6.sp,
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
            AkField(title, { title = it }, "Short title", Modifier.fillMaxWidth())
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("Detail ya context likho...", fontSize = 12.sp, color = palette.textMuted) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent.copy(alpha = 0.6f),
                    unfocusedBorderColor = palette.hairline,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = pinned,
                    onCheckedChange = { pinned = it },
                    colors = CheckboxDefaults.colors(checkedColor = palette.accent, uncheckedColor = palette.textMuted)
                )
                Text("Pin memory (priority AI context)", fontSize = 12.sp, color = palette.textSecondary)
            }
            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AkActionBtn("CANCEL", Modifier.weight(1f), secondary = true, onClick = onDismiss)
                AkActionBtn("SAVE", Modifier.weight(1f)) {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSave(category, title, content, pinned)
                    }
                }
            }
        }
    }
}
