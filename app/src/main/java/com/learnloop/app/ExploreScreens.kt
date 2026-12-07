package com.learnloop.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
internal fun MarkdownSearchScreen(
    repository: VaultRepository,
    refresh: Int,
    onOpen: (MarkdownFile) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Semua") }
    val types = listOf("Semua", "Entri", "Pertanyaan", "Pernyataan", "Misi", "Skill-node", "Checkpoint")
    val results = remember(query, type, refresh) { repository.searchMarkdown(query, type) }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Cari judul, isi, tautan, atau #tag") },
        singleLine = true
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        types.forEach { option ->
            if (option == type) Button(onClick = { type = option }) { Text(option) }
            else OutlinedButton(onClick = { type = option }) { Text(option) }
        }
    }
    Spacer(Modifier.height(8.dp))
    when {
        query.isBlank() -> Text("Cari catatan, ide, checkpoint, atau tag di seluruh vault.")
        results.isEmpty() -> Text("Tidak ada catatan yang cocok.")
        else -> Text("${results.size} catatan ditemukan")
    }
    results.forEach { file ->
        val title = Regex("(?m)^# (.+)$").find(file.content)?.groupValues?.get(1)
            ?: file.name.removeSuffix(".md")
        val typeLabel = file.content.lineSequence()
            .firstOrNull { it.startsWith("tipe:") }
            ?.substringAfter(':')?.trim() ?: file.path.substringBefore('/')
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onOpen(file) }
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text("$typeLabel · ${file.path}")
                val tags = Regex("(?m)^tags:\\s*\\[([^]]*)]").find(file.content)
                    ?.groupValues?.get(1)?.trim()
                if (!tags.isNullOrBlank()) Text("#${tags.replace(",", "  #").replace("\"", "").trim()}")
                val snippet = file.content.lineSequence()
                    .firstOrNull { line ->
                        query.trim().removePrefix("#").let { needle ->
                            needle.isNotBlank() && needle in line.lowercase()
                        }
                    }?.trim()
                if (!snippet.isNullOrBlank()) {
                    Text(snippet.take(160), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun MarkdownGraphScreen(
    repository: VaultRepository,
    refresh: Int,
    onChanged: () -> Unit
) {
    val snapshot = remember(refresh) { repository.graphSnapshot() }
    val nodes = snapshot.first
    val edges = snapshot.second
    var feedback by remember { mutableStateOf("Seret sebuah catatan ke catatan lain untuk membuat tautan [[Obsidian]].") }
    var selected by remember { mutableStateOf<GraphNode?>(null) }
    val positions = remember(nodes) { mutableStateMapOf<String, Offset>() }
    val edgeColor = MaterialTheme.colorScheme.outlineVariant
    val endpointColor = MaterialTheme.colorScheme.primary
    val typeColors = mapOf(
        "Entri" to MaterialTheme.colorScheme.primaryContainer,
        "Pertanyaan" to MaterialTheme.colorScheme.tertiaryContainer,
        "Pernyataan" to MaterialTheme.colorScheme.secondaryContainer,
        "Misi" to MaterialTheme.colorScheme.errorContainer,
        "Skill-node" to MaterialTheme.colorScheme.surfaceVariant,
        "Checkpoint" to MaterialTheme.colorScheme.inversePrimary,
        "Tujuan" to MaterialTheme.colorScheme.primaryContainer
    )

    Text("${nodes.size} catatan · ${edges.size} tautan")
    Text(feedback, style = MaterialTheme.typography.bodySmall)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        typeColors.forEach { (type, color) ->
            Box(
                Modifier.size(12.dp).clip(
                    when (type) {
                        "Pertanyaan" -> CircleShape
                        "Pernyataan" -> CutCornerShape(3.dp)
                        else -> RoundedCornerShape(3.dp)
                    }
                ).background(color)
            )
            Spacer(Modifier.width(4.dp))
            Text(type, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.width(8.dp))
        }
    }
    if (nodes.isEmpty()) {
        Text("Grafik akan muncul setelah ada catatan di vault.")
    } else {
        val groups = nodes.groupBy { graphColumn(it.type) }.toSortedMap()
        val boardHeight = maxOf(540, (groups.values.maxOfOrNull { it.size } ?: 1) * 112 + 40)
        Column(Modifier.fillMaxWidth().height(480.dp).horizontalScroll(rememberScrollState())) {
            Box(
                modifier = Modifier.width(850.dp).height(boardHeight.dp)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    edges.forEach { edge ->
                        val start = positions[edge.source]
                        val end = positions[edge.target]
                        if (start != null && end != null) {
                            drawLine(
                                color = edgeColor,
                                start = start,
                                end = end,
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = endpointColor,
                                radius = 4.dp.toPx(),
                                center = end
                            )
                        }
                    }
                }
                groups.forEach { (column, group) ->
                    group.forEachIndexed { index, node ->
                        var dragX by remember(node.path) { mutableFloatStateOf(0f) }
                        var dragY by remember(node.path) { mutableFloatStateOf(0f) }
                        val baseX = 12 + column * 208
                        val baseY = 16 + index * 112
                        Surface(
                            modifier = Modifier
                                .offset { IntOffset(baseX.dp.roundToPx() + dragX.roundToInt(), baseY.dp.roundToPx() + dragY.roundToInt()) }
                                .width(176.dp)
                                .height(84.dp)
                                .onGloballyPositioned { coordinates ->
                                    val topLeft = coordinates.positionInParent()
                                    val center = Offset(
                                        topLeft.x + coordinates.size.width / 2f,
                                        topLeft.y + coordinates.size.height / 2f
                                    )
                                    if (positions[node.path] != center) positions[node.path] = center
                                }
                                .clickable { selected = node }
                                .pointerInput(node.path, nodes, positions) {
                                    var start = Offset.Zero
                                    var delta = Offset.Zero
                                    detectDragGestures(
                                        onDragStart = {
                                            start = positions[node.path] ?: Offset.Zero
                                            delta = Offset.Zero
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            delta += amount
                                            dragX += amount.x
                                            dragY += amount.y
                                        },
                                        onDragEnd = {
                                            val endpoint = start + delta
                                            val target = nodes.asSequence()
                                                .filter { it.path != node.path }
                                                .mapNotNull { candidate ->
                                                    positions[candidate.path]?.let {
                                                        candidate to hypot(
                                                            (it.x - endpoint.x).toDouble(),
                                                            (it.y - endpoint.y).toDouble()
                                                        )
                                                    }
                                                }
                                                .minByOrNull { it.second }
                                            if (target != null && target.second <= 100.dp.toPx()) {
                                                runCatching {
                                                    repository.connectMarkdown(node.path, target.first.path)
                                                }.onSuccess {
                                                    feedback = "${node.title} terhubung ke ${target.first.title}."
                                                    onChanged()
                                                }.onFailure { error ->
                                                    feedback = error.message ?: "Tautan gagal dibuat."
                                                }
                                            } else {
                                                feedback = "Lepaskan pada catatan lain untuk membuat tautan."
                                            }
                                            dragX = 0f
                                            dragY = 0f
                                        },
                                        onDragCancel = {
                                            dragX = 0f
                                            dragY = 0f
                                        }
                                    )
                                },
                            shape = when (node.type) {
                                "Pertanyaan" -> CircleShape
                                "Pernyataan" -> CutCornerShape(18.dp)
                                "Misi" -> RoundedCornerShape(28.dp)
                                "Skill-node" -> RoundedCornerShape(4.dp)
                                else -> RoundedCornerShape(12.dp)
                            },
                            color = typeColors[node.type] ?: MaterialTheme.colorScheme.surfaceVariant,
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(node.type, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    node.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    selected?.let { node ->
        MarkdownPreviewDialog(
            file = MarkdownFile(node.path.substringAfterLast('/'), node.path, node.content),
            onDismiss = { selected = null },
            onSaveTags = { tags ->
                repository.saveTags(node.path, tags)
                selected = repository.markdownFile(node.path)?.let { file ->
                    GraphNode(file.path, node.title, node.type, file.content)
                }
                onChanged()
            }
        )
    }
}

@Composable
internal fun MarkdownPreviewDialog(
    file: MarkdownFile,
    onDismiss: () -> Unit,
    onSaveTags: (String) -> Unit
) {
    var tags by remember(file.path, file.content) {
        mutableStateOf(
            Regex("(?m)^tags:\\s*\\[([^]]*)]").find(file.content)
                ?.groupValues?.get(1)?.replace("\"", "").orEmpty()
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                Regex("(?m)^# (.+)$").find(file.content)?.groupValues?.get(1)
                    ?: file.name.removeSuffix(".md")
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(file.path, style = MaterialTheme.typography.labelSmall)
                Text(file.content, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tag, pisahkan dengan koma") },
                    placeholder = { Text("belajar, ide") },
                    singleLine = true
                )
                Text("Tag tersimpan dalam YAML frontmatter dan bisa dicari dengan #tag.")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSaveTags(tags)
                onDismiss()
            }) { Text("Simpan tag") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

private fun graphColumn(type: String): Int = when (type) {
    "Entri", "Tujuan" -> 0
    "Pertanyaan" -> 1
    "Pernyataan" -> 2
    else -> 3
}
