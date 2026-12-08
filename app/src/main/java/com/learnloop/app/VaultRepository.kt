package com.learnloop.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.time.temporal.ChronoUnit
import java.util.Locale

data class MarkdownFile(val name: String, val path: String, val content: String)

data class Achievement(
    val title: String,
    val date: String,
    val time: String,
    val session: String,
    val category: String,
    val body: String,
    val path: String
)

data class Idea(
    val id: String,
    val title: String,
    val type: String,
    val status: String,
    val body: String,
    val path: String
)

data class GraphNode(
    val path: String,
    val title: String,
    val type: String,
    val content: String
)

data class GraphEdge(val source: String, val target: String)

data class MissionRecommendation(val mission: MarkdownFile, val reason: String)

private data class ScoredMission(
    val score: Int,
    val mission: MarkdownFile,
    val goalMatches: Int,
    val recentMatches: Int,
    val questionMatches: Int,
    val duration: Int
)

class VaultRepository(private val context: Context) {
    private val preferences = context.getSharedPreferences("learnloop", Context.MODE_PRIVATE)
    private val internalRoot = File(context.filesDir, "LearnLoop")

    init {
        ensureDirectory("tujuan")
        ensureDirectory("skill-tree")
        ensureDirectory("misi")
        ensureDirectory("harian")
        ensureDirectory("entri")
        ensureDirectory("pertanyaan")
        ensureDirectory("pernyataan")
        ensureDirectory("review")
        ensureDirectory("_templates")
        seedDefaults()
    }

    fun goal(): String = preferences.getString("goal", "") ?: ""

    fun saveGoal(value: String) {
        preferences.edit().putString("goal", value.trim()).apply()
        if (value.isNotBlank()) {
            val title = value.trim()
            val yamlTitle = title.replace("\"", "\\\"").replace("\n", " ")
            writeIfMissing(
                "tujuan/tujuan.md",
                """---
tipe: tujuan
judul: "$yamlTitle"
dibuat: ${LocalDate.now()}
---
# $title

## Alasan
-

## Skill tree
- [[level-0-fondasi-diri]]
"""
            )
        }
    }

    fun consistentTime(): String = preferences.getString("consistent_time", "21:00") ?: "21:00"

    fun saveConsistentTime(value: String) {
        preferences.edit().putString("consistent_time", value).apply()
    }

    fun isSessionActive(session: String): Boolean =
        preferences.getBoolean("session_$session", true)

    fun setSessionActive(session: String, active: Boolean) {
        preferences.edit().putBoolean("session_$session", active).apply()
    }

    fun vaultDescription(): String {
        val uri = selectedTreeUri() ?: return "Penyimpanan lokal aplikasi"
        val folderName = DocumentFile.fromTreeUri(context, uri)?.name
        return folderName?.let { "Vault eksternal: $it" } ?: "Folder vault pilihan"
    }

    fun setVaultTree(uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        val destination = DocumentFile.fromTreeUri(context, uri)
            ?: error("Folder vault tidak dapat dibuka.")
        allMarkdownFiles().forEach { file ->
            var destinationPath = file.path
            var existing = findDocument(destination, destinationPath)
            if (existing != null) {
                val destinationContent = context.contentResolver.openInputStream(existing.uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                if (destinationContent == file.content) return@forEach
                val base = file.path.removeSuffix(".md")
                var suffix = 2
                while (existing != null) {
                    destinationPath = "$base-migrated-$suffix.md"
                    existing = findDocument(destination, destinationPath)
                    suffix++
                }
            }
            val target = ensureDocument(destination, destinationPath)
            context.contentResolver.openOutputStream(target.uri, "wt")?.use {
                it.write(file.content.toByteArray(Charsets.UTF_8))
            } ?: error("Tidak dapat memindahkan catatan ke vault: ${file.name}")
        }
        preferences.edit().putString("vault_tree_uri", uri.toString()).apply()
        seedDefaults()
        saveGoal(goal())
    }

    fun importMarkdown(uri: Uri): String {
        val content = context.contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: error("File Markdown tidak dapat dibaca.")
        val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameColumn >= 0 && cursor.moveToFirst()) cursor.getString(nameColumn) else null
        } ?: "catatan.md"
        require(name.endsWith(".md", ignoreCase = true)) { "Pilih file dengan ekstensi .md." }
        val type = frontmatterValue(content, "tipe")
        val importedGoal = if (type == "tujuan") {
            frontmatterValue(content, "judul")
                ?: Regex("(?m)^#\\s+(.+)$").find(content)?.groupValues?.get(1)
                ?: error("File tujuan harus memiliki judul di YAML `judul:` atau heading `#`.")
        } else {
            null
        }
        val directory = when (type) {
            "entri" -> "entri"
            "pertanyaan" -> "pertanyaan"
            "pernyataan" -> "pernyataan"
            "misi" -> "misi"
            "skill-node" -> "skill-tree"
            "tujuan" -> "tujuan"
            "review" -> "review"
            "checkpoint" -> "harian/impor"
            else -> "impor"
        }
        val safeName = name.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\p{Cntrl}]"), "")
        val base = safeName.removeSuffix(".md")
        var target = "$directory/$safeName"
        var suffix = 2
        while (read(target) != null) {
            target = "$directory/$base-$suffix.md"
            suffix++
        }
        write(target, content)
        importedGoal?.let {
            preferences.edit().putString("goal", it.trim()).apply()
        }
        return target
    }

    fun allMarkdownFiles(): List<MarkdownFile> {
        val uri = selectedTreeUri()
        if (uri == null) {
            if (!internalRoot.exists()) return emptyList()
            return internalRoot.walkTopDown()
                .filter { it.isFile && it.extension.equals("md", ignoreCase = true) }
                .map { file ->
                    MarkdownFile(
                        file.name,
                        file.relativeTo(internalRoot).invariantSeparatorsPath,
                        file.readText(Charsets.UTF_8)
                    )
                }.toList()
        }
        return collectMarkdown(
            DocumentFile.fromTreeUri(context, uri) ?: return emptyList(),
            ""
        )
    }

    fun searchMarkdown(query: String, type: String = "Semua"): List<MarkdownFile> {
        val needle = query.trim().removePrefix("#").lowercase(Locale.ROOT)
        if (needle.isBlank()) return emptyList()
        return allMarkdownFiles()
            .filter { type == "Semua" || nodeType(it.path, it.content) == type }
            .filter { file ->
                val tags = frontmatterValue(file.content, "tags").orEmpty()
                listOf(file.name, file.path, file.content, tags)
                    .any { needle in it.lowercase(Locale.ROOT) }
            }
            .sortedByDescending { it.path }
            .take(100)
    }

    fun graphSnapshot(): Pair<List<GraphNode>, List<GraphEdge>> {
        val includedDirectories = setOf(
            "entri", "pertanyaan", "pernyataan", "misi", "skill-tree", "tujuan", "harian"
        )
        val files = allMarkdownFiles().filter {
            it.path.substringBefore('/') in includedDirectories
        }.takeLast(160)
        val nodes = files.map { file ->
            GraphNode(
                path = file.path,
                title = Regex("(?m)^# (.+)$").find(file.content)?.groupValues?.get(1)
                    ?: file.name.removeSuffix(".md"),
                type = nodeType(file.path, file.content),
                content = file.content
            )
        }
        val pathByReference = mutableMapOf<String, String>()
        nodes.forEach { node ->
            val withoutExtension = node.path.removeSuffix(".md")
            listOf(
                withoutExtension,
                node.path.substringAfterLast('/').removeSuffix(".md"),
                frontmatterValue(node.content, "id")
            ).filterNotNull().forEach { reference ->
                pathByReference[reference.lowercase(Locale.ROOT)] = node.path
            }
        }
        val edges = buildSet {
            nodes.forEach { source ->
                Regex("\\[\\[([^\\]]+)]]").findAll(source.content).forEach { match ->
                    val targetReference = match.groupValues[1]
                        .substringBefore('|')
                        .substringBefore('#')
                        .trim()
                        .removeSuffix(".md")
                        .lowercase(Locale.ROOT)
                    pathByReference[targetReference]?.let { target ->
                        if (source.path != target) add(GraphEdge(source.path, target))
                    }
                }
            }
        }
        return nodes to edges.toList()
    }

    fun markdownFile(path: String): MarkdownFile? =
        allMarkdownFiles().firstOrNull { it.path == path }

    fun updateMarkdown(path: String, content: String) {
        require(path.endsWith(".md", ignoreCase = true)) { "Pilih file Markdown yang valid." }
        require(path.split('/').none { it.isBlank() || it == "." || it == ".." }) {
            "Lokasi catatan tidak valid."
        }
        require('\\' !in path) { "Lokasi catatan tidak valid." }
        if (read(path) == null) error("Catatan tidak ditemukan.")
        write(path, content)
    }

    fun saveTags(path: String, rawTags: String) {
        val content = read(path) ?: error("Catatan tidak ditemukan.")
        val tags = rawTags.split(',')
            .map { it.trim().removePrefix("#").lowercase(Locale.ROOT) }
            .map { it.replace(Regex("[^a-z0-9_-]"), "") }
            .filter { it.isNotBlank() }
            .distinct()
        val line = if (tags.isEmpty()) "" else "tags: [${tags.joinToString(", ") { "\"$it\"" }}]"
        val existing = Regex("(?m)^tags:\\s*.*$")
        val updated = if (existing.containsMatchIn(content)) {
            existing.replace(content, line)
        } else {
            val frontmatter = Regex("(?s)\\A---\\r?\\n.*?\\r?\\n---").find(content)
            when {
                line.isEmpty() -> content
                frontmatter == null -> "---\n$line\n---\n\n$content"
                else -> content.replaceRange(frontmatter.range.last, frontmatter.range.last, "\n$line")
            }
        }
        write(path, updated)
    }

    fun connectMarkdown(sourcePath: String, targetPath: String) {
        require(sourcePath != targetPath) { "Pilih dua catatan yang berbeda." }
        val source = read(sourcePath) ?: error("Catatan sumber tidak ditemukan.")
        val target = read(targetPath) ?: error("Catatan tujuan tidak ditemukan.")
        val link = "[[${targetPath.removeSuffix(".md")}]]"
        if (link in source) return

        val sectionPattern = Regex("(?ms)^## Tautan terkait\\s*\\n(.*?)(?=\\n## |\\z)")
        val section = sectionPattern.find(source)
        val updated = if (section == null) {
            "${source.trimEnd()}\n\n## Tautan terkait\n- $link\n"
        } else {
            source.replaceRange(
                section.range,
                "## Tautan terkait\n${section.groupValues[1].trimEnd()}\n- $link\n"
            )
        }
        write(sourcePath, updated)
    }

    fun writeWeeklyReview(): MarkdownFile {
        val today = LocalDate.now()
        val week = today.get(WeekFields.ISO.weekOfWeekBasedYear())
        val year = today.get(WeekFields.ISO.weekBasedYear())
        val monday = today.with(WeekFields.ISO.dayOfWeek(), 1)
        val sunday = monday.plusDays(6)
        val weekEntries = entries().filter {
            val date = runCatching { LocalDate.parse(it.date) }.getOrNull()
            date != null && date >= monday && date <= sunday
        }
        val checkpointFiles = allMarkdownFiles()
            .filter { it.path.startsWith("harian/") && it.path.endsWith(".md") }
            .filter {
                frontmatterValue(it.content, "tanggal")?.let { date ->
                    runCatching { LocalDate.parse(date) }.getOrNull()?.let { it >= monday && it <= sunday }
                } == true
            }
        val completedMissions = missions().count {
            frontmatterValue(it.content, "selesai_pada")?.let { date ->
                runCatching { LocalDate.parse(date) }.getOrNull()?.let { it >= monday && it <= sunday }
            } == true
        }
        val countsByCategory = categories.associateWith { category ->
            weekEntries.count { it.category == category }
        }
        val openQuestions = ideas("pertanyaan")
            .filter { it.status == "terbuka" }
            .joinToString("\n") { "- [[${it.nameWithoutExtension()}]]" }
            .ifBlank { "-" }
        val checkpointLinks = checkpointFiles.joinToString("\n") {
            "- [[${it.path.removeSuffix(".md")}]]"
        }.ifBlank { "-" }
        val path = "review/$year-W${week.toString().padStart(2, '0')}.md"
        val content = """---
tipe: review
minggu: $year-W${week.toString().padStart(2, '0')}
dibuat: $today
---
# Review $year-W${week.toString().padStart(2, '0')}

## Statistik
- Checkpoint terisi: ${checkpointFiles.size} / 21
- Total pencapaian: ${weekEntries.size}
- Misi mikro selesai: $completedMissions

## Checkpoint minggu ini
$checkpointLinks

## Pencapaian per kategori
${countsByCategory.entries.joinToString("\n") { "- ${it.key.replaceFirstChar { c -> c.uppercase() }}: ${it.value}" }}

## Pertanyaan yang masih terbuka
$openQuestions

## Satu hal paling berkembang minggu ini
-

## Fokus minggu depan
-
"""
        write(path, content)
        return MarkdownFile(path.substringAfterLast('/'), path, content)
    }

    fun saveAchievement(
        session: String,
        title: String,
        body: String,
        category: String,
        duration: String
    ) {
        val date = LocalDate.now().toString()
        val prefix = "$date-$session-"
        val nextNumber = listAllMarkdown("entri")
            .mapNotNull { it.name.takeIf { name -> name.startsWith(prefix) }
                ?.removePrefix(prefix)?.substringBefore('-')?.toIntOrNull() }
            .maxOrNull()?.plus(1) ?: 1
        val safeTitle = title.trim().replace(Regex("\\s+"), " ")
        val slug = slugify(safeTitle).ifBlank { "pencapaian" }
        val path = "entri/$date-$session-${nextNumber.toString().padStart(2, '0')}-$slug.md"
        val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val durationLine = duration.toIntOrNull()?.let { "durasi_menit: $it\n" } ?: ""
        write(
            path,
            """---
tipe: entri
tanggal: $date
waktu: $time
sesi: $session
checkpoint: "[[checkpoint-$session]]"
kategori: $category
$durationLine---
# $safeTitle

## Apa yang aku lakukan/dapat
$body

## Kenapa ini membuat aku lebih baik
-

## Pertanyaan turunan
-

## Pernyataan
-
"""
        )
        updateCheckpoint(session, "selesai", path)
    }

    fun markCheckpointEmpty(session: String) {
        updateCheckpoint(session, "kosong", null)
    }

    fun entries(): List<Achievement> = listAllMarkdown("entri")
        .mapNotNull { file ->
            val title = Regex("(?m)^# (.+)$").find(file.content)?.groupValues?.get(1) ?: return@mapNotNull null
            Achievement(
                title = title,
                date = frontmatterValue(file.content, "tanggal") ?: "",
                time = frontmatterValue(file.content, "waktu") ?: "",
                session = frontmatterValue(file.content, "sesi") ?: "",
                category = frontmatterValue(file.content, "kategori") ?: "lainnya",
                body = sectionBody(file.content, "Apa yang aku lakukan/dapat"),
                path = file.path
            )
        }
        .sortedByDescending { it.path }

    fun ideas(type: String): List<Idea> = listAllMarkdown(type)
        .mapNotNull { file ->
            val title = Regex("(?m)^# (.+)$").find(file.content)?.groupValues?.get(1) ?: return@mapNotNull null
            Idea(
                id = frontmatterValue(file.content, "id") ?: "",
                title = title,
                type = type,
                status = frontmatterValue(file.content, "status") ?: "terbuka",
                body = sectionBody(
                    file.content,
                    if (type == "pertanyaan") "Konteks" else "Penjelasan"
                ),
                path = file.path
            )
        }
        .sortedByDescending { it.path }

    fun saveIdea(type: String, title: String, body: String, related: String) {
        val prefix = if (type == "pertanyaan") "Q" else "S"
        val number = (ideas(type).mapNotNull { it.id.substringAfter('-', "").toIntOrNull() }.maxOrNull() ?: 0) + 1
        val id = "$prefix-${number.toString().padStart(4, '0')}"
        val safeTitle = title.trim().replace(Regex("\\s+"), " ")
        val slug = slugify(safeTitle).ifBlank { "catatan" }
        val folder = if (type == "pertanyaan") "pertanyaan" else "pernyataan"
        val date = LocalDate.now().toString()
        val safeRelated = related.replace(Regex("\\s+"), " ").trim()
        val relatedLink = safeRelated.takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("[[")) it else "[[$it]]"
        } ?: ""
        val metadata = if (type == "pertanyaan") {
            """status: terbuka
dibuat: $date
berasal_dari: "$relatedLink"
"""
        } else {
            val questions = if (relatedLink.isBlank()) "[]" else "[\"$relatedLink\"]"
            """keyakinan: sedang
dibuat: $date
memunculkan: $questions
"""
        }
        val section = if (type == "pertanyaan") "Konteks" else "Penjelasan"
        write(
            "$folder/$id-$slug.md",
            """---
tipe: $type
id: $id
$metadata---
# $safeTitle

## $section
$body

## ${if (type == "pertanyaan") "Jawaban sementara" else "Bukti/sumber"}
-
"""
        )
        if (type == "pernyataan" && relatedLink.isNotBlank()) {
            val question = ideas("pertanyaan").firstOrNull {
                it.path.substringAfterLast('/').removeSuffix(".md") == relatedLink.removePrefix("[[").removeSuffix("]]")
            }
            if (question != null) {
                val questionContent = read(question.path) ?: return
                val statementLink = "[[$id-$slug]]"
                val updated = questionContent
                    .replace(Regex("(?m)^status:\\s*.*$"), "status: terjawab")
                    .replace(
                        Regex("(?m)^dijawab_oleh:\\s*.*$"),
                        "dijawab_oleh: [\"$statementLink\"]"
                    )
                    .let { current ->
                        if ("dijawab_oleh:" in current) current
                        else current.replace("---\n# ", "dijawab_oleh: [\"$statementLink\"]\n---\n# ")
                    }
                write(question.path, updated)
            }
        }
    }

    fun missions(): List<MarkdownFile> = listAllMarkdown("misi").sortedBy { it.name }

    fun skillNodes(): List<MarkdownFile> = listAllMarkdown("skill-tree")
        .sortedBy { frontmatterValue(it.content, "level")?.toIntOrNull() ?: Int.MAX_VALUE }

    fun recommendedMission(): MarkdownFile? = missionRecommendation()?.mission

    fun missionRecommendation(): MissionRecommendation? {
        val unfinished = missions().filter { frontmatterValue(it.content, "status") != "selesai" }
        val nextEmptyCheckpoint = listAllMarkdown("harian")
            .filter { frontmatterValue(it.content, "status") in setOf("kosong", "selesai") }
            .maxWithOrNull(
                compareBy<MarkdownFile> { frontmatterValue(it.content, "tanggal").orEmpty() }
                    .thenBy {
                        when (frontmatterValue(it.content, "sesi")) {
                            "pagi" -> 0
                            "siang" -> 1
                            else -> 2
                        }
                    }
            )
        if (nextEmptyCheckpoint?.let { frontmatterValue(it.content, "status") } == "kosong") {
            unfinished.firstOrNull {
                frontmatterValue(it.content, "durasi_menit")?.toIntOrNull() == 2
            }?.let {
                return MissionRecommendation(it, "Misi 2 menit dipilih agar mudah memulai kembali.")
            }
        }

        val openQuestions = overdueQuestions().filter { it.id.isNotBlank() }
        openQuestions.forEach { question ->
            val name = "M-${question.id}-pertanyaan-terbuka"
            val path = "misi/$name.md"
            writeIfMissing(
                path,
                """---
tipe: misi
id: $name
durasi_menit: 5
status: belum
---
# Cari jawaban: ${question.title}

## Tujuan
Cari satu sumber yang membantu menjawab [[${question.path.substringAfterLast('/').removeSuffix(".md")}]].

## Langkah
- [ ] Cari satu sumber tepercaya
- [ ] Catat jawaban sementara
- [ ] Simpan kesimpulan sebagai pernyataan
"""
            )
        }
        val available = missions().filter { frontmatterValue(it.content, "status") != "selesai" }
        if (available.isEmpty()) return null

        val recentEntries = entries().take(7)
        val goalTerms = recommendationTerms(goal())
        val recentTerms = recommendationTerms(
            recentEntries.joinToString(" ") { "${it.title} ${it.body}" }
        )
        val questionTerms = recommendationTerms(openQuestions.joinToString(" ") { it.title })
        val feelingConfused = recentEntries.any { it.body.contains("bingung", ignoreCase = true) }
        val scored = available.map { mission ->
            val missionTerms = recommendationTerms("${mission.name} ${mission.content}")
            val goalMatches = missionTerms.intersect(goalTerms).size
            val recentMatches = missionTerms.intersect(recentTerms).size
            val questionMatches = missionTerms.intersect(questionTerms).size
            val duration = frontmatterValue(mission.content, "durasi_menit")?.toIntOrNull() ?: 10
            var score = goalMatches * 5 + recentMatches * 2 + questionMatches * 8
            score += (10 - duration.coerceIn(2, 10))
            if (feelingConfused && duration <= 5) score += 12
            ScoredMission(score, mission, goalMatches, recentMatches, questionMatches, duration)
        }
        val selected = scored.maxWithOrNull(
            compareBy<ScoredMission> { it.score }
                .thenByDescending { it.mission.path }
        ) ?: return null
        val reason = when {
            selected.questionMatches > 0 ->
                "Berkaitan dengan pertanyaan yang masih terbuka."
            selected.goalMatches > 0 && selected.recentMatches > 0 ->
                "Selaras dengan tujuan dan catatan belajarmu."
            feelingConfused && selected.duration <= 5 ->
                "Misi singkat diprioritaskan karena ada catatan tentang kebingungan."
            selected.recentMatches > 0 -> "Berkaitan dengan hal yang baru kamu pelajari."
            selected.goalMatches > 0 -> "Selaras dengan tujuan belajarmu."
            else -> "Dipilih dari misi singkat yang belum selesai."
        }
        return MissionRecommendation(selected.mission, reason)
    }

    fun completeMission(path: String) {
        val content = read(path) ?: return
        if (frontmatterValue(content, "status") == "selesai") return
        val updated = content
            .replace(Regex("(?m)^status: belum$"), "status: selesai")
            .replace("---\n# ", "selesai_pada: ${LocalDate.now()}\n---\n# ")
        write(path, updated)
        val completedCount = missions().count {
            frontmatterValue(it.content, "status") == "selesai"
        }
        if (completedCount >= 3) {
            val foundation = read("skill-tree/level-0-fondasi-diri.md")
                ?: error("Node fondasi diri tidak ditemukan di vault.")
            write(
                "skill-tree/level-0-fondasi-diri.md",
                foundation.replace(Regex("(?m)^status: terbuka$"), "status: selesai")
            )
            val nextNode = read("skill-tree/level-1-literasi-digital.md")
                ?: error("Node literasi digital tidak ditemukan di vault.")
            write(
                "skill-tree/level-1-literasi-digital.md",
                nextNode.replace(Regex("(?m)^status: terkunci$"), "status: terbuka")
            )
        }
    }

    fun checkpointStatus(date: String, session: String): String? =
        read("harian/$date/checkpoint-$session.md")?.let { frontmatterValue(it, "status") }

    fun summaryStats(): Map<String, Int> {
        val today = LocalDate.now()
        val monday = today.with(WeekFields.ISO.dayOfWeek(), 1)
        val all = entries()
        val weekCheckpoints = listAllMarkdown("harian").filter {
            frontmatterValue(it.content, "status") in setOf("selesai", "kosong") &&
                frontmatterValue(it.content, "tanggal")?.let { date ->
                    runCatching { LocalDate.parse(date) }.getOrNull()?.let { it >= monday && it <= today }
                } == true
        }
        val weekEntries = all.count {
            runCatching { LocalDate.parse(it.date) }.getOrNull()?.let { it >= monday && it <= today } == true
        }
        return mapOf(
            "checkpoints" to weekCheckpoints.size,
            "entries" to weekEntries,
            "missions" to missions().count {
                frontmatterValue(it.content, "selesai_pada")?.let { date ->
                    runCatching { LocalDate.parse(date) }.getOrNull()?.let { it >= monday && it <= today }
                } == true
            }
        )
    }

    fun streak(): Int {
        val datesWithCheckpoints = listAllMarkdown("harian")
            .filter { frontmatterValue(it.content, "status") in setOf("selesai", "kosong") }
            .mapNotNull { frontmatterValue(it.content, "tanggal") }
            .toSet()
        var date = LocalDate.now()
        if (date.toString() !in datesWithCheckpoints) date = date.minusDays(1)
        var result = 0
        while (date.toString() in datesWithCheckpoints) {
            result++
            date = date.minusDays(1)
        }
        return result
    }

    fun overdueQuestions(): List<Idea> = ideas("pertanyaan").filter { question ->
        question.status == "terbuka" && frontmatterValue(
            read(question.path).orEmpty(),
            "dibuat"
        )?.let { created ->
            runCatching { LocalDate.parse(created) }.getOrNull()?.let {
                ChronoUnit.DAYS.between(it, LocalDate.now()) > 3
            }
        } == true
    }

    private fun updateCheckpoint(session: String, status: String, addedPath: String?) {
        val date = LocalDate.now().toString()
        val path = "harian/$date/checkpoint-$session.md"
        val oldContent = read(path).orEmpty()
        val entrySection = Regex("(?ms)^## Entri\\s*\\n(.*?)(?=\\n## |\\z)")
            .find(oldContent)?.groupValues?.get(1).orEmpty()
        val links = Regex("(?m)^- \\[\\[(.+?)]]$")
            .findAll(entrySection)
            .map { it.groupValues[1] }
            .toMutableList()
        addedPath?.substringAfterLast('/')?.removeSuffix(".md")?.let {
            if (it !in links) links.add(it)
        }
        val finalStatus = if (links.isNotEmpty()) "selesai" else status
        val entryLinks = if (links.isEmpty()) "-\n" else links.joinToString("\n") { "- [[$it]]\n" }
        write(
            path,
            """---
tipe: checkpoint
tanggal: $date
sesi: $session
status: $finalStatus
---
# Checkpoint $session — $date

**Pertanyaan:** Sejak terakhir kali, apa satu hal yang membuat kamu sedikit lebih baik dari sebelumnya?

## Entri
$entryLinks
## Misi mikro sesi ini
- [[${nextMissionName()}]]

## Lanjutkan di sesi berikutnya
-

## Catatan
-
"""
        )
    }

    private fun nextMissionName(): String =
        missions().firstOrNull { frontmatterValue(it.content, "status") != "selesai" }
            ?.name?.removeSuffix(".md") ?: "semua-misi-selesai"

    private fun seedDefaults() {
        val templates = mapOf(
            "_templates/tujuan.md" to """---
tipe: tujuan
judul: Menjadi AI Engineer
identitas: "Saya adalah orang yang belajar sedikit setiap hari."
dibuat: ${LocalDate.now()}
jam_konsisten: "21:00"
checkpoint_aktif: [pagi, siang, malam]
---
# Menjadi AI Engineer

## Alasan
-

## Gambaran tujuan
- Hal yang ingin saya capai:
- Kemampuan yang ingin saya bangun:

## Skill tree
- [[level-0-fondasi-diri]]
""",
            "_templates/checkpoint.md" to """---
tipe: checkpoint
tanggal: {{tanggal}}
sesi: {{pagi|siang|malam}}
rentang: "{{06:00-12:00}}"
status: {{selesai|kosong|terlewat}}
mood: {{1-5}}
energi: {{1-5}}
---
# Checkpoint {{sesi}} — {{tanggal}}

**Pertanyaan:** Sejak terakhir kali, apa satu hal yang membuat kamu sedikit lebih baik dari sebelumnya?

## Entri
- [[{{entri-01}}]]

## Misi mikro sesi ini
- [[{{misi}}]]

## Lanjutkan di sesi berikutnya
-

## Catatan
-
""",
            "_templates/entri.md" to """---
tipe: entri
tanggal: {{tanggal}}
sesi: {{pagi|siang|malam}}
checkpoint: "[[{{checkpoint}}]]"
kategori: {{belajar|kesehatan|kebiasaan|proyek|sosial|lainnya}}
durasi_menit: {{opsional}}
---
# {{judul-pencapaian}}

## Apa yang aku lakukan/dapat
-

## Kenapa ini membuat aku lebih baik
-

## Pertanyaan turunan
- [[Q-....]]

## Pernyataan
- [[S-....]]
""",
            "_templates/misi-mikro.md" to """---
tipe: misi
id: M-{{nomor}}
node: "[[{{skill-node}}]]"
durasi_menit: {{2-10}}
sesi_disarankan: {{pagi|siang|malam}}
status: {{belum|berjalan|selesai}}
---
# {{judul-misi}}

## Tujuan (satu konsep saja)
-

## Langkah
- [ ] Cari/baca:
- [ ] Tulis ulang dengan kata-kata sendiri (1–3 kalimat)
- [ ] Buat 1 pertanyaan baru

## Output
- Catatan: [[{{entri}}]]

## Sumber
-
""",
            "_templates/pertanyaan.md" to """---
tipe: pertanyaan
id: Q-{{nomor}}
status: {{terbuka|terjawab}}
dibuat: {{tanggal}}
berasal_dari: "[[{{entri-atau-pernyataan}}]]"
dijawab_oleh: ["[[S-....]]"]
---
# {{isi-pertanyaan}}

## Konteks
-

## Jawaban sementara
-
""",
            "_templates/pernyataan.md" to """---
tipe: pernyataan
id: S-{{nomor}}
keyakinan: {{rendah|sedang|tinggi}}
dibuat: {{tanggal}}
memunculkan: ["[[Q-....]]"]
sumber:
---
# {{isi-pernyataan}}

## Penjelasan
-

## Bukti/sumber
-
""",
            "_templates/skill-node.md" to """---
tipe: skill-node
level: {{0-5}}
prasyarat: ["[[{{node-sebelumnya}}]]"]
status: {{terkunci|terbuka|selesai}}
---
# {{nama-node}}

## Kenapa penting
-

## Daftar misi mikro
- [ ] [[M-....]]
- [ ] [[M-....]]

## Kriteria selesai
- Bisa menjelaskan dengan kata-kata sendiri.
- Bisa memberi 1 contoh.
""",
            "_templates/review-mingguan.md" to """---
tipe: review
minggu: {{YYYY-Www}}
---
# Review {{minggu}}

## Statistik
- Checkpoint terisi: _ / 21
- Total pencapaian: _
- Misi mikro selesai: _

## Pencapaian per kategori
- Belajar: _
- Kesehatan: _
- Kebiasaan: _
- Proyek: _
- Sosial: _

## Pertanyaan yang masih terbuka
-

## Satu hal paling berkembang minggu ini
-

## Fokus minggu depan
-
"""
        )
        templates.forEach { (path, content) -> writeIfMissing(path, content) }
        writeIfMissing(
            "skill-tree/level-0-fondasi-diri.md",
            """---
tipe: skill-node
level: 0
status: terbuka
---
# Fondasi diri

## Kenapa penting
Membangun kebiasaan kecil agar belajar terasa realistis dan berkelanjutan.

## Daftar misi mikro
- [[M-0001-apa-itu-ai]]
- [[M-0002-catatan-markdown]]
- [[M-0003-satu-pertanyaan]]
- [[M-0004-riset-tokoh]]
- [[M-0005-hal-ingin-dibuat]]

## Kriteria selesai
- Bisa menjelaskan dengan kata-kata sendiri.
- Bisa memberi satu contoh.
"""
        )
        writeIfMissing(
            "skill-tree/level-1-literasi-digital.md",
            """---
tipe: skill-node
level: 1
prasyarat: ["[[level-0-fondasi-diri]]"]
status: terkunci
---
# Literasi digital

## Kenapa penting
Memahami dasar pencarian informasi, istilah teknologi, dan catatan digital.

## Kriteria selesai
- Bisa menyimpan sumber tepercaya.
- Bisa menjelaskan istilah teknologi dasar.
"""
        )
        val missions = listOf(
            Triple("M-0001-apa-itu-ai", "Apa itu AI?", 5),
            Triple("M-0002-catatan-markdown", "Buat catatan Markdown pertama", 5),
            Triple("M-0003-satu-pertanyaan", "Tulis satu pertanyaan yang membuat penasaran", 2),
            Triple("M-0004-riset-tokoh", "Cari satu tokoh teknologi dan satu faktanya", 7),
            Triple("M-0005-hal-ingin-dibuat", "Tulis tiga hal yang ingin kamu buat dengan AI", 5)
        )
        missions.forEach { (filename, title, minutes) ->
            writeIfMissing(
                "misi/$filename.md",
                """---
tipe: misi
id: ${filename.substringBefore('-').uppercase(Locale.ROOT)}-${filename.substringAfter('-').substringBefore('-')}
durasi_menit: $minutes
status: belum
---
# $title

## Tujuan (satu konsep saja)
Pelajari satu hal kecil dan tuliskan dengan kata-katamu sendiri.

## Langkah
- [ ] Cari atau baca tentang topik ini
- [ ] Tulis ulang dalam 1–3 kalimat
- [ ] Buat satu pertanyaan baru

## Output
-
"""
            )
        }
    }

    private fun frontmatterValue(content: String, key: String): String? =
        Regex("(?m)^${Regex.escape(key)}:\\s*\"?([^\"\\n]+)\"?\\s*$")
            .find(content)?.groupValues?.get(1)?.trim()

    private fun nodeType(path: String, content: String): String {
        val fromFrontmatter = frontmatterValue(content, "tipe")
        val type = fromFrontmatter ?: when (path.substringBefore('/')) {
            "entri" -> "entri"
            "pertanyaan" -> "pertanyaan"
            "pernyataan" -> "pernyataan"
            "misi" -> "misi"
            "skill-tree" -> "skill-node"
            "tujuan" -> "tujuan"
            "harian" -> "checkpoint"
            else -> "lainnya"
        }
        return type.replaceFirstChar { it.uppercase() }
    }

    private fun sectionBody(content: String, heading: String): String {
        val match = Regex("(?ms)^## ${Regex.escape(heading)}\\s*\\n(.*?)(?=\\n## |\\z)")
            .find(content)?.groupValues?.get(1)?.trim()
        return match?.takeUnless { it == "-" }.orEmpty()
    }

    private fun slugify(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')

    private fun writeIfMissing(path: String, content: String) {
        if (read(path) == null) write(path, content)
    }

    private fun write(path: String, content: String) {
        val uri = selectedTreeUri()
        if (uri == null) {
            val target = File(internalRoot, path)
            target.parentFile?.mkdirs()
            target.writeText(content, Charsets.UTF_8)
            return
        }
        val root = DocumentFile.fromTreeUri(context, uri)
            ?: error("Folder vault tidak dapat dibuka.")
        val target = ensureDocument(root, path)
        context.contentResolver.openOutputStream(target.uri, "wt")?.use {
            it.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Tidak dapat menulis file Markdown: $path")
    }

    private fun read(path: String): String? {
        val uri = selectedTreeUri()
        if (uri == null) {
            val file = File(internalRoot, path)
            return if (file.isFile) file.readText(Charsets.UTF_8) else null
        }
        val file = findDocument(DocumentFile.fromTreeUri(context, uri) ?: return null, path) ?: return null
        return context.contentResolver.openInputStream(file.uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        }
    }

    private fun ensureDirectory(path: String) {
        val uri = selectedTreeUri()
        if (uri == null) {
            File(internalRoot, path).mkdirs()
        } else {
            var current = DocumentFile.fromTreeUri(context, uri)
                ?: error("Folder vault tidak dapat dibuka.")
            path.split('/').filter { it.isNotBlank() }.forEach { part ->
                var next = current.findFile(part)
                if (next == null || !next.isDirectory) {
                    next?.delete()
                    next = current.createDirectory(part)
                }
                current = next ?: error("Tidak dapat membuat folder vault: $path")
            }
        }
    }

    private fun listAllMarkdown(path: String): List<MarkdownFile> {
        val uri = selectedTreeUri()
        if (uri == null) {
            val directory = File(internalRoot, path)
            if (!directory.exists()) return emptyList()
            return directory.walkTopDown()
                .filter { it.isFile && it.extension.equals("md", ignoreCase = true) }
                .map { file ->
                    MarkdownFile(
                        file.name,
                        file.relativeTo(internalRoot).invariantSeparatorsPath,
                        file.readText(Charsets.UTF_8)
                    )
                }.toList()
        }
        val directory = findDocument(DocumentFile.fromTreeUri(context, uri) ?: return emptyList(), path)
            ?: return emptyList()
        return collectMarkdown(directory, path)
    }

    private fun collectMarkdown(directory: DocumentFile, parentPath: String): List<MarkdownFile> =
        directory.listFiles().flatMap { child ->
            val childName = child.name ?: return@flatMap emptyList()
            val path = if (parentPath.isBlank()) childName else "$parentPath/$childName"
            when {
                child.isDirectory -> collectMarkdown(child, path)
                child.name?.endsWith(".md", ignoreCase = true) == true -> {
                    val content = context.contentResolver.openInputStream(child.uri)
                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: return@flatMap emptyList()
                    listOf(MarkdownFile(child.name ?: "", path, content))
                }
                else -> emptyList()
            }
        }

    private fun ensureDocument(root: DocumentFile, path: String): DocumentFile {
        var current = root
        val parts = path.split('/').filter { it.isNotBlank() }
        parts.forEachIndexed { index, part ->
            val isFile = index == parts.lastIndex && part.endsWith(".md")
            var next = current.findFile(part)
            if (next == null || (isFile && next.isDirectory) || (!isFile && !next.isDirectory)) {
                next?.delete()
                next = if (isFile) current.createFile("text/markdown", part)
                else current.createDirectory(part)
            }
            current = next ?: error("Tidak dapat membuat lokasi vault: $path")
        }
        return current
    }

    private fun findDocument(root: DocumentFile, path: String): DocumentFile? {
        var current = root
        path.split('/').filter { it.isNotBlank() }.forEach { part ->
            current = current.findFile(part) ?: return null
        }
        return current
    }

    private fun selectedTreeUri(): Uri? =
        preferences.getString("vault_tree_uri", null)?.let(Uri::parse)

    private fun recommendationTerms(text: String): Set<String> {
        val stopWords = setOf(
            "dan", "atau", "yang", "untuk", "dengan", "dari", "pada", "dalam",
            "tentang", "satu", "apa", "saya", "aku", "ingin", "bisa", "buat",
            "cari", "tulis", "baca", "belajar", "misi", "mikro", "ini", "itu"
        )
        val shortTerms = setOf("ai", "ml", "llm", "ui", "ux", "sql")
        return Regex("[\\p{L}\\p{N}]+")
            .findAll(text.lowercase(Locale.ROOT))
            .map { it.value }
            .filter { (it.length >= 3 || it in shortTerms) && it !in stopWords }
            .toSet()
    }

    private val categories =
        listOf("belajar", "kesehatan", "kebiasaan", "proyek", "sosial", "lainnya")

    private fun Idea.nameWithoutExtension(): String =
        path.substringAfterLast('/').removeSuffix(".md")
}
