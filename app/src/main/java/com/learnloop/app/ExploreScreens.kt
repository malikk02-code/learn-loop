package com.learnloop.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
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
        NotebookCard(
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
    var layoutMode by remember { mutableStateOf("Tipe") }
    val layout = remember(nodes, edges, layoutMode) {
        createGraphLayout(nodes, edges, layoutMode)
    }
    var feedback by remember { mutableStateOf("Seret sebuah catatan ke catatan lain untuk membuat tautan [[Obsidian]].") }
    var selected by remember { mutableStateOf<GraphNode?>(null) }
    val positions = remember(nodes) { mutableStateMapOf<String, Offset>() }
    var zoom by remember(nodes) { mutableFloatStateOf(1f) }
    var pan by remember(nodes) { mutableStateOf(Offset.Zero) }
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
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("Tipe", "Relasi").forEach { option ->
            if (layoutMode == option) Button(onClick = { layoutMode = option }) { Text(option) }
            else OutlinedButton(onClick = {
                layoutMode = option
                zoom = 1f
                pan = Offset.Zero
            }) { Text(option) }
        }
        OutlinedButton(onClick = { zoom = (zoom * 0.8f).coerceAtLeast(0.5f) }) { Text("−") }
        Text("${(zoom * 100).roundToInt()}%")
        OutlinedButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(2.5f) }) { Text("+") }
        OutlinedButton(onClick = {
            zoom = 1f
            pan = Offset.Zero
        }) { Text("Reset tampilan") }
    }
    Text("Cubit untuk zoom atau geser ruang kosong untuk menggeser graph.", style = MaterialTheme.typography.bodySmall)
    if (nodes.isEmpty()) {
        Text("Grafik akan muncul setelah ada catatan di vault.")
    } else {
        Column(
            Modifier.fillMaxWidth().height(480.dp)
                .horizontalScroll(rememberScrollState())
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier.width(layout.width.dp).height(layout.height.dp)
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = pan.x
                        translationY = pan.y
                    }
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Canvas(
                    Modifier.fillMaxSize().pointerInput(layoutMode) {
                        detectTransformGestures { _, panChange, zoomChange, _ ->
                            zoom = (zoom * zoomChange).coerceIn(0.5f, 2.5f)
                            pan += panChange
                        }
                    }
                ) {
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
                nodes.forEach { node ->
                    val base = layout.positions[node.path] ?: Offset(12f, 12f)
                    var dragX by remember(node.path) { mutableFloatStateOf(0f) }
                    var dragY by remember(node.path) { mutableFloatStateOf(0f) }
                    Surface(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    base.x.dp.roundToPx() + dragX.roundToInt(),
                                    base.y.dp.roundToPx() + dragY.roundToInt()
                                )
                            }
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
            },
            onSaveMarkdown = { content ->
                repository.updateMarkdown(node.path, content)
                selected = null
                onChanged()
            }
        )
    }
}

private data class GraphLayout(
    val width: Float,
    val height: Float,
    val positions: Map<String, Offset>
)

private fun createGraphLayout(
    nodes: List<GraphNode>,
    edges: List<GraphEdge>,
    mode: String
): GraphLayout {
    if (nodes.isEmpty()) return GraphLayout(850f, 540f, emptyMap())
    val groups = nodes.groupBy { graphColumn(it.type) }.toSortedMap()
    if (mode == "Tipe") {
        val height = maxOf(540f, (groups.values.maxOfOrNull { it.size } ?: 1) * 112f + 40f)
        val positions = groups.flatMap { (column, group) ->
            group.mapIndexed { index, node ->
                node.path to Offset(12f + column * 208f, 16f + index * 112f)
            }
        }.toMap()
        return GraphLayout(850f, height, positions)
    }

    val count = nodes.size.coerceAtLeast(1)
    val side = max(850f, kotlin.math.ceil(sqrt(count.toFloat())).toInt() * 220f)
    val degree = mutableMapOf<String, Int>()
    edges.forEach { edge ->
        degree[edge.source] = (degree[edge.source] ?: 0) + 1
        degree[edge.target] = (degree[edge.target] ?: 0) + 1
    }
    val ordered = nodes.sortedWith(
        compareByDescending<GraphNode> { degree[it.path] ?: 0 }.thenBy { it.path }
    )
    val coordinates = ordered.associate {
        it.path to Offset(side / 2f - 88f, side / 2f - 42f)
    }.toMutableMap()
    val goldenAngle = 2.3999631f
    ordered.forEachIndexed { index, node ->
        if (index > 0) {
            val fraction = index.toFloat() / (count - 1).coerceAtLeast(1)
            val radius = min(side * 0.42f, max(110f, side * 0.42f * sqrt(fraction)))
            val angle = index * goldenAngle
            coordinates[node.path] = Offset(
                side / 2f - 88f + kotlin.math.cos(angle) * radius,
                side / 2f - 42f + kotlin.math.sin(angle) * radius
            )
        }
    }
    val indexByPath = ordered.mapIndexed { index, node -> node.path to index }.toMap()
    val edgeIndexes = edges.mapNotNull { edge ->
        val source = indexByPath[edge.source]
        val target = indexByPath[edge.target]
        if (source == null || target == null) null else source to target
    }
    val x = FloatArray(count) { coordinates.getValue(ordered[it].path).x }
    val y = FloatArray(count) { coordinates.getValue(ordered[it].path).y }
    val idealDistance = sqrt(side * side / count)
    var temperature = side * 0.04f
    repeat(45) {
        val dx = FloatArray(count)
        val dy = FloatArray(count)
        for (first in 0 until count) {
            for (second in first + 1 until count) {
                val distanceX = x[first] - x[second]
                val distanceY = y[first] - y[second]
                val distance = sqrt(distanceX * distanceX + distanceY * distanceY).coerceAtLeast(0.1f)
                val force = idealDistance * idealDistance / distance
                val forceX = distanceX / distance * force
                val forceY = distanceY / distance * force
                dx[first] += forceX
                dy[first] += forceY
                dx[second] -= forceX
                dy[second] -= forceY
            }
        }
        edgeIndexes.forEach { (source, target) ->
            val distanceX = x[source] - x[target]
            val distanceY = y[source] - y[target]
            val distance = sqrt(distanceX * distanceX + distanceY * distanceY).coerceAtLeast(0.1f)
            val force = distance * distance / idealDistance * 0.025f
            val forceX = distanceX / distance * force
            val forceY = distanceY / distance * force
            dx[source] -= forceX
            dy[source] -= forceY
            dx[target] += forceX
            dy[target] += forceY
        }
        for (index in 0 until count) {
            val distance = sqrt(dx[index] * dx[index] + dy[index] * dy[index]).coerceAtLeast(0.1f)
            val step = min(distance, temperature)
            x[index] = (x[index] + dx[index] / distance * step).coerceIn(12f, side - 188f)
            y[index] = (y[index] + dy[index] / distance * step).coerceIn(12f, side - 96f)
        }
        temperature *= 0.94f
    }
    val positions = ordered.mapIndexed { index, node ->
        node.path to Offset(x[index], y[index])
    }.toMap()
    return GraphLayout(side, side, positions)
}

@Composable
internal fun MarkdownPreviewDialog(
    file: MarkdownFile,
    onDismiss: () -> Unit,
    onSaveTags: (String) -> Unit,
    onSaveMarkdown: (String) -> Unit
) {
    var tags by remember(file.path, file.content) {
        mutableStateOf(
            Regex("(?m)^tags:\\s*\\[([^]]*)]").find(file.content)
                ?.groupValues?.get(1)?.replace("\"", "").orEmpty()
        )
    }
    var editing by remember(file.path) { mutableStateOf(false) }
    var draft by remember(file.path, file.content) { mutableStateOf(file.content) }
    var saveError by remember(file.path) { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                Regex("(?m)^# (.+)$").find(if (editing) draft else file.content)?.groupValues?.get(1)
                    ?: file.name.removeSuffix(".md")
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(file.path, style = MaterialTheme.typography.labelSmall)
                if (editing) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Isi Markdown") },
                        minLines = 12
                    )
                } else {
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
                saveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = {
                    if (editing) {
                        try {
                            onSaveMarkdown(draft)
                            onDismiss()
                        } catch (error: Exception) {
                            saveError = error.message ?: "Catatan gagal disimpan."
                        }
                    } else {
                        draft = file.content
                        editing = true
                        saveError = null
                    }
                }) { Text(if (editing) "Simpan Markdown" else "Edit Markdown") }
                if (!editing) {
                    TextButton(onClick = {
                        try {
                            onSaveTags(tags)
                            onDismiss()
                        } catch (error: Exception) {
                            saveError = error.message ?: "Tag gagal disimpan."
                        }
                    }) { Text("Simpan tag") }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (editing) {
                    editing = false
                    draft = file.content
                    saveError = null
                } else {
                    onDismiss()
                }
            }) { Text(if (editing) "Batal" else "Tutup") }
        },
    )
}

private fun graphColumn(type: String): Int = when (type) {
    "Entri", "Tujuan" -> 0
    "Pertanyaan" -> 1
    "Pernyataan" -> 2
    else -> 3
}
