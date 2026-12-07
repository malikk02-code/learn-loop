package com.learnloop.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val sessions = listOf("pagi", "siang", "malam")
private val categories = listOf("belajar", "kesehatan", "kebiasaan", "proyek", "sosial", "lainnya")
private val tabs = listOf("Beranda", "Catat", "Skill", "Ide", "Jejak", "Atur")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = VaultRepository(applicationContext)
        ReminderScheduler(applicationContext).scheduleAll()
        setContent {
            MaterialTheme {
                LearnLoopApp(repository, intent.getStringExtra(CheckpointReminderReceiver.EXTRA_ID))
            }
        }
    }
}

@Composable
private fun LearnLoopApp(repository: VaultRepository, reminderSession: String?) {
    val context = LocalContext.current
    var goal by remember { mutableStateOf(repository.goal()) }
    var selectedTab by remember { mutableStateOf(if (reminderSession != null) "Catat" else tabs.first()) }
    var refresh by remember { mutableIntStateOf(0) }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) ReminderScheduler(context).scheduleAll()
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val treePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                repository.setVaultTree(uri)
                refresh++
            } catch (error: Exception) {
                android.widget.Toast.makeText(
                    context,
                    error.message ?: "Folder vault tidak dapat digunakan.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    if (goal.isBlank()) {
        OnboardingScreen(onSave = {
            repository.saveGoal(it)
            goal = repository.goal()
            refresh++
        })
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Text(tab.take(1)) },
                        label = { Text(tab, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    ) { padding ->
        Surface(
            modifier = Modifier.fillMaxSize().padding(padding).statusBarsPadding()
        ) {
            when (selectedTab) {
                "Beranda" -> HomeScreen(repository, goal, refresh, onNavigate = { selectedTab = it })
                "Catat" -> CheckpointScreen(repository, refresh, onChanged = { refresh++ })
                "Skill" -> SkillScreen(repository, refresh, onChanged = { refresh++ })
                "Ide" -> IdeasScreen(repository, refresh, onChanged = { refresh++ })
                "Jejak" -> HistoryScreen(repository, refresh)
                else -> SettingsScreen(
                    repository = repository,
                    onChooseVault = { treePicker.launch(null) },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    refresh = refresh,
                    onChanged = { refresh++ }
                )
            }
        }
    }
}

@Composable
private fun OnboardingScreen(onSave: (String) -> Unit) {
    var goal by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text("LearnLoop", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Kamu bisa meminjam pengetahuan dari orang mati.")
        Spacer(Modifier.height(28.dp))
        Text("Mulai dari arah yang ingin kamu tuju.", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = goal,
            onValueChange = { goal = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Contoh: Saya ingin menjadi AI Engineer") },
            minLines = 2
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onSave(goal) },
            enabled = goal.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Buat ruang belajar")
        }
        Spacer(Modifier.height(8.dp))
        Text("Data disimpan sebagai file Markdown di vault LearnLoop.")
    }
}

@Composable
private fun HomeScreen(
    repository: VaultRepository,
    goal: String,
    refresh: Int,
    onNavigate: (String) -> Unit
) {
    val date = LocalDate.now().toString()
    val currentSession = currentSession()
    val status = remember(refresh) { repository.checkpointStatus(date, currentSession) }
    val mission = remember(refresh) { repository.recommendedMission() }
    val streak = remember(refresh) { repository.streak() }
    PageColumn(title = "Beranda") {
        Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")))
        Spacer(Modifier.height(12.dp))
        Card {
            Column(Modifier.padding(18.dp)) {
                Text("Arahmu", style = MaterialTheme.typography.labelLarge)
                Text(goal, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Kamu adalah orang yang belajar sedikit setiap hari.")
            }
        }
        Spacer(Modifier.height(12.dp))
        Card {
            Column(Modifier.padding(18.dp)) {
                Text("Checkpoint $currentSession", style = MaterialTheme.typography.titleMedium)
                Text(checkpointLabel(status))
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onNavigate("Catat") }) { Text("Catat pencapaian") }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Streak checkpoint: $streak ${if (streak == 1) "hari" else "hari"}")
        Spacer(Modifier.height(12.dp))
        Card {
            Column(Modifier.padding(18.dp)) {
                Text("Misi mikro berikutnya", style = MaterialTheme.typography.titleMedium)
                if (mission == null) {
                    Text("Semua misi contoh selesai. Kamu bisa terus mencatat hal baru.")
                } else {
                    Text(missionTitle(mission.content))
                    Text("Durasi ${frontmatterValue(mission.content, "durasi_menit") ?: "5"} menit")
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { onNavigate("Skill") }) { Text("Lihat misi") }
                }
            }
        }
    }
}

@Composable
private fun CheckpointScreen(
    repository: VaultRepository,
    refresh: Int,
    onChanged: () -> Unit
) {
    var entrySession by remember { mutableStateOf<String?>(null) }
    val today = LocalDate.now().toString()
    PageColumn(title = "Checkpoint hari ini") {
        Text("Titik refleksi, bukan blok belajar. Catat hal kecil yang membuatmu lebih baik.")
        sessions.forEach { session ->
            val active = repository.isSessionActive(session)
            val status = remember(refresh, session) { repository.checkpointStatus(today, session) }
            val sessionEntries = remember(refresh, session) {
                repository.entries().filter { it.date == today && it.session == session }
            }
            Spacer(Modifier.height(12.dp))
            Card {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(session.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        Text(if (!active) "Nonaktif" else checkpointLabel(status))
                    }
                    Text(sessionRange(session))
                    sessionEntries.forEach { Text("• ${it.title} (${it.category})") }
                    if (active) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { entrySession = session }) { Text("+ Pencapaian") }
                            OutlinedButton(onClick = {
                                repository.markCheckpointEmpty(session)
                                onChanged()
                            }, enabled = sessionEntries.isEmpty()) { Text("Belum ada") }
                        }
                    }
                }
            }
        }
    }
    entrySession?.let { session ->
        AchievementDialog(
            session = session,
            onDismiss = { entrySession = null },
            onSave = { title, body, category, duration ->
                repository.saveAchievement(session, title, body, category, duration)
                entrySession = null
                onChanged()
            }
        )
    }
}

@Composable
private fun AchievementDialog(
    session: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.first()) }
    var duration by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah pencapaian — $session") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(title, { title = it }, label = { Text("Apa yang kamu lakukan/dapat?") })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(body, { body = it }, label = { Text("Ceritakan sedikit (opsional)") }, minLines = 2)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    duration,
                    { duration = it.filter(Char::isDigit) },
                    label = { Text("Durasi menit (opsional)") }
                )
                Spacer(Modifier.height(8.dp))
                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                categories.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = category == item, onClick = { category = item })
                        Text(item.replaceFirstChar { it.uppercase() })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), body.trim(), category, duration) },
                enabled = title.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun SkillScreen(repository: VaultRepository, refresh: Int, onChanged: () -> Unit) {
    val missions = remember(refresh) { repository.missions() }
    val nodes = remember(refresh) { repository.skillNodes() }
    PageColumn(title = "Skill tree") {
        Text("Tujuan: ${repository.goal()}")
        nodes.forEach { node ->
            Spacer(Modifier.height(8.dp))
            Card {
                Column(Modifier.padding(16.dp)) {
                    val level = frontmatterValue(node.content, "level") ?: "?"
                    val status = frontmatterValue(node.content, "status") ?: "terbuka"
                    Text("Level $level · ${missionTitle(node.content)}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        when (status) {
                            "terkunci" -> "Terkunci — selesaikan tiga misi mikro untuk membukanya."
                            "selesai" -> "Selesai"
                            else -> "Terbuka"
                        }
                    )
                }
            }
        }
        missions.forEach { mission ->
            val done = frontmatterStatus(mission.content) == "selesai"
            Spacer(Modifier.height(8.dp))
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text(missionTitle(mission.content), style = MaterialTheme.typography.titleMedium)
                    Text("${frontmatterValue(mission.content, "durasi_menit") ?: "5"} menit · ${if (done) "Selesai" else "Belum selesai"}")
                    if (!done) {
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            repository.completeMission(mission.path)
                            onChanged()
                        }) { Text("Tandai selesai") }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdeasScreen(repository: VaultRepository, refresh: Int, onChanged: () -> Unit) {
    var type by remember { mutableStateOf("pertanyaan") }
    var showDialog by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("pertanyaan") }
    var panel by remember { mutableStateOf("Catatan") }
    var preview by remember { mutableStateOf<MarkdownFile?>(null) }
    val ideas = remember(refresh, filter) { repository.ideas(filter) }
    PageColumn(title = "Ide") {
        Text("Simpan hal yang belum jelas dan hal yang mulai kamu yakini.")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Catatan", "Grafik", "Cari").forEach { option ->
                if (panel == option) Button(onClick = { panel = option }) { Text(option) }
                else OutlinedButton(onClick = { panel = option }) { Text(option) }
            }
        }
        when (panel) {
            "Grafik" -> MarkdownGraphScreen(
                repository = repository,
                refresh = refresh,
                onChanged = onChanged
            )
            "Cari" -> MarkdownSearchScreen(
                repository = repository,
                refresh = refresh,
                onOpen = { preview = it }
            )
            else -> {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (filter == "pertanyaan") Button(onClick = { filter = "pertanyaan" }) { Text("Pertanyaan") }
                    else OutlinedButton(onClick = { filter = "pertanyaan" }) { Text("Pertanyaan") }
                    if (filter == "pernyataan") Button(onClick = { filter = "pernyataan" }) { Text("Pernyataan") }
                    else OutlinedButton(onClick = { filter = "pernyataan" }) { Text("Pernyataan") }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    type = filter
                    showDialog = true
                }) { Text(if (filter == "pertanyaan") "+ Pertanyaan" else "+ Pernyataan") }
                if (ideas.isEmpty()) Text("Belum ada catatan. Mulai dari satu hal kecil.")
                ideas.forEach { idea ->
                    Spacer(Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            preview = repository.markdownFile(idea.path)
                        }
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(idea.title, style = MaterialTheme.typography.titleMedium)
                            Text("${idea.id} · ${idea.status}")
                            if (idea.body.isNotBlank()) Text(idea.body)
                        }
                    }
                }
            }
        }
    }
    if (showDialog) {
        IdeaDialog(type, onDismiss = { showDialog = false }, onSave = { title, body, related ->
            repository.saveIdea(type, title, body, related)
            showDialog = false
            onChanged()
        })
    }
    preview?.let { file ->
        MarkdownPreviewDialog(
            file = file,
            onDismiss = { preview = null },
            onSaveTags = { tags ->
                repository.saveTags(file.path, tags)
                onChanged()
            }
        )
    }
}

@Composable
private fun IdeaDialog(
    type: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var related by remember { mutableStateOf("") }
    val question = type == "pertanyaan"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (question) "Pertanyaan baru" else "Pernyataan baru") },
        text = {
            Column {
                OutlinedTextField(title, { title = it }, label = { Text(if (question) "Apa yang ingin kamu cari tahu?" else "Apa yang kamu yakini/pelajari?") })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(body, { body = it }, label = { Text(if (question) "Konteks" else "Penjelasan") }, minLines = 2)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(related, { related = it }, label = { Text("Tautan terkait, mis. [[nama-file]]") })
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), body.trim(), related.trim()) },
                enabled = title.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun HistoryScreen(repository: VaultRepository, refresh: Int) {
    val stats = remember(refresh) { repository.summaryStats() }
    val entries = remember(refresh) { repository.entries() }
    var generatedReview by remember { mutableStateOf<String?>(null) }
    PageColumn(title = "Jejak kemajuan") {
        Card {
            Column(Modifier.padding(16.dp)) {
                Text("Ringkasan", style = MaterialTheme.typography.titleMedium)
                Text("Checkpoint tercatat: ${stats["checkpoints"] ?: 0}")
                Text("Total pencapaian: ${stats["entries"] ?: 0}")
                Text("Misi mikro selesai: ${stats["missions"] ?: 0}")
                Text("Streak checkpoint: ${repository.streak()} hari")
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            generatedReview = repository.writeWeeklyReview().path
        }) {
            Text("Buat review mingguan Markdown")
        }
        generatedReview?.let { Text("Review tersimpan: $it") }
        Spacer(Modifier.height(12.dp))
        Text("Pencapaian terbaru", style = MaterialTheme.typography.titleMedium)
        if (entries.isEmpty()) Text("Pencapaianmu akan muncul di sini.")
        entries.take(50).forEach { entry ->
            Spacer(Modifier.height(8.dp))
            Card {
                Column(Modifier.padding(14.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.titleSmall)
                    Text("${entry.date} · ${entry.session} · ${entry.category}")
                    if (entry.body.isNotBlank()) Text(entry.body)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    repository: VaultRepository,
    onChooseVault: () -> Unit,
    onRequestNotifications: () -> Unit,
    refresh: Int,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    var time by remember { mutableStateOf(repository.consistentTime()) }
    var fileMessage by remember { mutableStateOf<String?>(null) }
    var exportedFile by remember { mutableStateOf<MarkdownFile?>(null) }
    var showExportPicker by remember { mutableStateOf(false) }
    val markdownFiles = remember(refresh) { repository.allMarkdownFiles() }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                fileMessage = "Diimpor ke ${repository.importMarkdown(uri)}"
                onChanged()
            } catch (error: Exception) {
                fileMessage = error.message ?: "File Markdown gagal diimpor."
            }
        }
    }
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val selected = exportedFile
        if (uri != null && selected != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(selected.content.toByteArray(Charsets.UTF_8))
                } ?: error("Tidak dapat membuat file Markdown.")
                fileMessage = "Diekspor: ${selected.name}"
            } catch (error: Exception) {
                fileMessage = error.message ?: "File Markdown gagal diekspor."
            }
        }
        exportedFile = null
    }
    PageColumn(title = "Pengaturan") {
        Text("Jam pengingat konsisten")
        OutlinedTextField(
            value = time,
            onValueChange = { time = it.filter { char -> char.isDigit() || char == ':' }.take(5) },
            label = { Text("HH:MM") },
            singleLine = true
        )
        Button(onClick = {
            if (Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(time)) {
                repository.saveConsistentTime(time)
                ReminderScheduler(context).scheduleAll()
                onChanged()
                fileMessage = "Pengingat konsisten disimpan."
            } else {
                fileMessage = "Masukkan jam dengan format 24 jam, misalnya 21:00."
            }
        }) { Text("Simpan jam") }
        Spacer(Modifier.height(12.dp))
        Text("Checkpoint aktif", style = MaterialTheme.typography.titleMedium)
        sessions.forEach { session ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(session.replaceFirstChar { it.uppercase() }, modifier = Modifier.weight(1f))
                Switch(
                    checked = repository.isSessionActive(session),
                    onCheckedChange = {
                        repository.setSessionActive(session, it)
                        ReminderScheduler(context).scheduleAll()
                        onChanged()
                    }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Vault Markdown", style = MaterialTheme.typography.titleMedium)
        Text(repository.vaultDescription())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onChooseVault) { Text("Pilih folder vault") }
            OutlinedButton(onClick = {
                importPicker.launch(arrayOf("text/markdown", "text/plain"))
            }) { Text("Impor .md") }
        }
        OutlinedButton(onClick = {
            if (markdownFiles.isEmpty()) fileMessage = "Belum ada file Markdown untuk diekspor."
            else showExportPicker = true
        }) { Text("Ekspor catatan .md") }
        fileMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Text("Folder LearnLoop berisi tujuan, checkpoint, entri, misi, ide, dan template Markdown.")
        Spacer(Modifier.height(8.dp))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Text("Izin notifikasi belum aktif.")
            OutlinedButton(onClick = onRequestNotifications) { Text("Aktifkan notifikasi") }
        }
        Text("Pengingat harian muncul sebagai notifikasi. Android dapat menundanya saat mode hemat baterai aktif.")
    }
    if (showExportPicker) {
        AlertDialog(
            onDismissRequest = { showExportPicker = false },
            title = { Text("Pilih catatan untuk diekspor") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    markdownFiles.forEach { file ->
                        TextButton(onClick = {
                            exportedFile = file
                            showExportPicker = false
                            exportPicker.launch(file.name)
                        }) {
                            Text(file.path)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportPicker = false }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun PageColumn(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

private fun currentSession(): String {
    val hour = LocalTime.now().hour
    return when {
        hour in 6..12 -> "pagi"
        hour in 13..18 -> "siang"
        else -> "malam"
    }
}

private fun sessionRange(session: String): String = when (session) {
    "pagi" -> "06.00–12.00"
    "siang" -> "13.00–18.00"
    else -> "19.00–24.00"
}

private fun checkpointLabel(status: String?): String = when (status) {
    "selesai" -> "Sudah diisi"
    "kosong" -> "Belum ada — tercatat"
    else -> "Belum dicatat"
}

private fun frontmatterValue(content: String, key: String): String? =
    Regex("(?m)^${Regex.escape(key)}:\\s*\"?([^\"\\n]+)\"?\\s*$")
        .find(content)?.groupValues?.get(1)?.trim()

private fun frontmatterStatus(content: String): String? = frontmatterValue(content, "status")

private fun missionTitle(content: String): String =
    Regex("(?m)^# (.+)$").find(content)?.groupValues?.get(1) ?: "Misi mikro"
