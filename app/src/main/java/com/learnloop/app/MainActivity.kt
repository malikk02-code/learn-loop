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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val sessions = listOf("pagi", "siang", "malam")
private val categories = listOf("belajar", "kesehatan", "kebiasaan", "proyek", "sosial", "lainnya")
private val tabs = listOf("Beranda", "Ide")
private val LocalOpenSettings = staticCompositionLocalOf<() -> Unit> { {} }

class MainActivity : ComponentActivity() {
    private val pendingReminderSession = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingReminderSession.value = intent.getStringExtra(CheckpointReminderReceiver.EXTRA_ID)
        val repository = VaultRepository(applicationContext)
        ReminderScheduler(applicationContext).scheduleAll()
        setContent {
            LearnLoopTheme {
                LearnLoopApp(
                    repository = repository,
                    reminderSession = pendingReminderSession.value,
                onReminderHandled = {
                    pendingReminderSession.value = null
                    intent.removeExtra(CheckpointReminderReceiver.EXTRA_ID)
                }
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingReminderSession.value = intent.getStringExtra(CheckpointReminderReceiver.EXTRA_ID)
    }
}

@Composable
private fun LearnLoopApp(
    repository: VaultRepository,
    reminderSession: String?,
    onReminderHandled: () -> Unit
) {
    val context = LocalContext.current
    var goal by remember { mutableStateOf(repository.goal()) }
    var selectedTab by remember { mutableStateOf(tabs.first()) }
    var selectedSession by remember {
        mutableStateOf(reminderSession?.takeIf { it in sessions } ?: currentSession())
    }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(reminderSession) {
        if (reminderSession != null) {
            selectedTab = "Beranda"
            if (reminderSession in sessions) selectedSession = reminderSession
        }
    }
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

    LearnLoopTheme(session = selectedSession.takeIf { selectedTab == "Beranda" }) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    tabs.forEach { label ->
                        NavigationBarItem(
                            selected = selectedTab == label,
                            onClick = { selectedTab = label },
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.secondary,
                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            icon = {
                                Text(
                                    if (label == "Beranda") "⌂" else "◎",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        ) { padding ->
            Surface(
                modifier = Modifier.fillMaxSize().padding(padding).statusBarsPadding(),
                color = MaterialTheme.colorScheme.background
            ) {
                CompositionLocalProvider(LocalOpenSettings provides { selectedTab = "Atur" }) {
                    when (selectedTab) {
                        "Beranda" -> HomeScreen(
                            repository = repository,
                            goal = goal,
                            refresh = refresh,
                            selectedSession = selectedSession,
                            reminderSession = reminderSession,
                            onSessionSelected = { selectedSession = it },
                            onReminderHandled = onReminderHandled,
                            onChanged = { refresh++ }
                        )
                        "Ide" -> IdeasScreen(repository, refresh, onChanged = { refresh++ })
                        else -> SettingsScreen(
                            repository = repository,
                            onChooseVault = { treePicker.launch(null) },
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            refresh = refresh,
                            onChanged = {
                                goal = repository.goal()
                                refresh++
                            },
                            onBack = { selectedTab = "Beranda" }
                        )
                    }
                }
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
    selectedSession: String,
    reminderSession: String?,
    onSessionSelected: (String) -> Unit,
    onReminderHandled: () -> Unit,
    onChanged: () -> Unit
) {
    val date = LocalDate.now().toString()
    val streak = remember(refresh) { repository.streak() }
    val selectedEntries = remember(refresh, date, selectedSession) {
        repository.entries().filter { it.date == date && it.session == selectedSession }
    }
    val previousSessions = remember(refresh, date, selectedSession) {
        repository.entries()
            .filter { it.date < date && it.session == selectedSession }
            .groupBy { it.date }
            .toSortedMap(compareByDescending { it })
            .entries
            .take(5)
    }
    var entrySession by remember { mutableStateOf<String?>(null) }
    var showReminder by remember(reminderSession) { mutableStateOf(reminderSession != null) }
    val sessionBoundaryReminder = reminderSession in sessions
    val reminderTarget = reminderSession?.takeIf { it in sessions } ?: selectedSession
    val todayLabel = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale("id", "ID"))
    )
    PageColumn(
        title = "LearnLoop",
        eyebrow = todayLabel,
        subtitle = "Tujuan: $goal",
        badge = "🔥  $streak ${if (streak == 1) "hari" else "hari"}"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sessions.forEach { session ->
                val selected = session == selectedSession
                val icon = when (session) {
                    "pagi" -> "☀"
                    "siang" -> "☁"
                    else -> "☾"
                }
                val label = when (session) {
                    "pagi" -> "Pagi"
                    "siang" -> "Siang"
                    else -> "Malam"
                }
                if (selected) {
                    Button(
                        onClick = { onSessionSelected(session) },
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("$icon  $label", maxLines = 1)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onSessionSelected(session) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("$icon  $label", maxLines = 1)
                    }
                }
            }
        }

        NotebookCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        "Refleksi sesi ${sessionDisplayName(selectedSession)} · ${sessionRange(selectedSession)}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    "Apa yang sudah kamu lakukan hari ini?",
                    style = MaterialTheme.typography.headlineSmall
                )
                Button(
                    onClick = { entrySession = selectedSession },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+  Tambah pencapaian")
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Hari ini — Sesi ${sessionDisplayName(selectedSession)}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${selectedEntries.size} pencapaian",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selectedEntries.isEmpty()) {
            NotebookCard {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Belum ada pencapaian di sesi ini.")
                    OutlinedButton(
                        onClick = {
                            repository.markCheckpointEmpty(selectedSession)
                            onChanged()
                        }
                    ) {
                        Text("Belum ada — catat sesi")
                    }
                }
            }
        } else {
            selectedEntries.forEach { entry ->
                NotebookCard {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (entry.time.isNotBlank()) {
                                Text(
                                    entry.time.replace(':', '.'),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                entry.category.replaceFirstChar { it.uppercase() },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (entry.body.isNotBlank()) {
                            Text(entry.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Riwayat Sesi ${sessionDisplayName(selectedSession)}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${sessionDisplayName(selectedSession)} saja",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        if (previousSessions.isEmpty()) {
            Text(
                "Riwayat sesi sebelumnya akan muncul di sini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            previousSessions.forEach { (entryDate, dayEntries) ->
                val parsedDate = runCatching { LocalDate.parse(entryDate) }.getOrNull()
                val dateLabel = when (parsedDate) {
                    LocalDate.now().minusDays(1) -> "Kemarin"
                    null -> entryDate
                    else -> parsedDate.format(
                        DateTimeFormatter.ofPattern("EEEE, d MMM", Locale("id", "ID"))
                    )
                }
                NotebookCard {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "$dateLabel · ${sessionDisplayName(selectedSession)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        dayEntries.forEach { entry ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    entry.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    entry.category.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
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
    if (showReminder && reminderSession != null) {
        AlertDialog(
            onDismissRequest = {
                showReminder = false
                onReminderHandled()
            },
            title = {
                Text(
                    if (sessionBoundaryReminder) {
                        "Sesi ${sessionDisplayName(reminderTarget)} selesai"
                    } else {
                        "Waktunya refleksi"
                    }
                )
            },
            text = {
                Text(
                    if (sessionBoundaryReminder) {
                        "Apa yang sudah kamu lakukan di sesi ini?"
                    } else {
                        "Apa satu hal kecil yang membuatmu lebih baik hari ini?"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showReminder = false
                    entrySession = reminderTarget
                    onReminderHandled()
                }) {
                    Text("Tambah pencapaian")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    repository.markCheckpointEmpty(reminderTarget)
                    showReminder = false
                    onReminderHandled()
                    onChanged()
                }) {
                    Text("Belum ada")
                }
            }
        )
    }
}

@Composable
private fun CheckpointScreen(
    repository: VaultRepository,
    refresh: Int,
    onChanged: () -> Unit
) {
    var entrySession by remember { mutableStateOf<String?>(null) }
    var selectedSession by remember { mutableStateOf(currentSession()) }
    val today = LocalDate.now().toString()
    PageColumn(
        title = "Checkpoint",
        eyebrow = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale("id", "ID"))),
        subtitle = "Titik refleksi, bukan blok belajar."
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            sessions.forEach { session ->
                val selected = session == selectedSession
                if (selected) {
                    Button(
                        onClick = { selectedSession = session },
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Text(sessionDisplayName(session))
                    }
                } else {
                    OutlinedButton(onClick = { selectedSession = session }, modifier = Modifier.weight(1f)) {
                        Text(sessionDisplayName(session))
                    }
                }
            }
        }
        sessions.filter { it == selectedSession }.forEach { session ->
            val active = repository.isSessionActive(session)
            val status = remember(refresh, session) { repository.checkpointStatus(today, session) }
            val sessionEntries = remember(refresh, session) {
                repository.entries().filter { it.date == today && it.session == session }
            }
            Spacer(Modifier.height(12.dp))
            NotebookCard {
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
    PageColumn(title = "Skill Tree", eyebrow = "Tujuan: ${repository.goal()}",
        subtitle = "Misi mikro 2–10 menit") {
        Text("${nodes.count { frontmatterValue(it.content, "status") != "terkunci" }} dari ${nodes.size} level terbuka",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        nodes.forEach { node ->
            NotebookCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val level = frontmatterValue(node.content, "level") ?: "?"
                    val status = frontmatterValue(node.content, "status") ?: "terbuka"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Level $level: ${missionTitle(node.content)}", modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium)
                        Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                            color = if (status == "selesai") MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer) {
                            Text(when (status) { "terkunci" -> "Terkunci"; "selesai" -> "Selesai"; else -> "Terbuka" },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        when (status) {
                            "terkunci" -> "Terkunci — selesaikan tiga misi mikro untuk membukanya."
                            "selesai" -> "Fondasi yang sudah kamu bangun."
                            else -> "Pilih satu langkah kecil untuk dilanjutkan."
                        }, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val linkedMissions = missions.filter { node.content.contains(it.name.removeSuffix(".md")) }
                    if (linkedMissions.isNotEmpty()) {
                        Text("MISI MIKRO", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary)
                        linkedMissions.forEach { mission ->
                            val done = frontmatterStatus(mission.content) == "selesai"
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (done) "✓" else "○", color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(end = 10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(missionTitle(mission.content), style = MaterialTheme.typography.bodyMedium)
                                    Text("${frontmatterValue(mission.content, "durasi_menit") ?: "5"} menit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!done && status != "terkunci") {
                                    TextButton(onClick = {
                                        repository.completeMission(mission.path)
                                        onChanged()
                                    }) { Text("Selesai") }
                                }
                            }
                        }
                    }
                }
            }
        }
        val unassignedMissions = missions.filter { mission -> nodes.none { it.content.contains(mission.name.removeSuffix(".md")) } }
        unassignedMissions.forEach { mission ->
            val done = frontmatterStatus(mission.content) == "selesai"
            NotebookCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    var panel by remember { mutableStateOf("Split") }
    var preview by remember { mutableStateOf<MarkdownFile?>(null) }
    val questions = remember(refresh) { repository.ideas("pertanyaan") }
    val statements = remember(refresh) { repository.ideas("pernyataan") }
    PageColumn(title = "Panel Ide", subtitle = "Simpan pertanyaan dan hal yang mulai kamu yakini.") {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Split", "Graph", "Cari", "Flashcard").forEach { option ->
                if (panel == option) Button(onClick = { panel = option }) { Text(option) }
                else OutlinedButton(onClick = { panel = option }) { Text(option) }
            }
        }
        when (panel) {
            "Graph" -> MarkdownGraphScreen(
                repository = repository,
                refresh = refresh,
                onChanged = onChanged
            )
            "Cari" -> MarkdownSearchScreen(
                repository = repository,
                refresh = refresh,
                onOpen = { preview = it }
            )
            "Flashcard" -> FlashcardScreen(repository, refresh)
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                    IdeaCollection("Pernyataan", "S", statements.map { it.id to it.title }, statements.map { it.id to it.status }, statements.map { it.id to it.body },
                        "Belum ada pernyataan.", modifier = Modifier.weight(1f),
                        onAdd = { type = "pernyataan"; showDialog = true },
                        onOpen = { id -> preview = repository.markdownFile(statements.first { it.id == id }.path) })
                    IdeaCollection("Pertanyaan", "Q", questions.map { it.id to it.title }, questions.map { it.id to it.status }, questions.map { it.id to it.body },
                        "Belum ada pertanyaan.", modifier = Modifier.weight(1f),
                        onAdd = { type = "pertanyaan"; showDialog = true },
                        onOpen = { id -> preview = repository.markdownFile(questions.first { it.id == id }.path) })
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
            },
            onSaveMarkdown = { content ->
                repository.updateMarkdown(file.path, content)
                onChanged()
            }
        )
    }
}

@Composable
private fun IdeaCollection(
    title: String,
    marker: String,
    titles: List<Pair<String, String>>,
    statuses: List<Pair<String, String>>,
    bodies: List<Pair<String, String>>,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title.uppercase(), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("($marker)", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary)
            }
            TextButton(onClick = onAdd, contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) {
                Text("+", style = MaterialTheme.typography.titleMedium)
            }
        }
        if (titles.isEmpty()) {
            NotebookCard {
                Text(emptyMessage, modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            titles.forEach { (id, text) ->
                val status = statuses.firstOrNull { it.first == id }?.second.orEmpty()
                val body = bodies.firstOrNull { it.first == id }?.second.orEmpty()
                NotebookCard(modifier = Modifier.fillMaxWidth().clickable { onOpen(id) }) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(id, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.weight(1f))
                            Text(status.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(text, style = MaterialTheme.typography.titleSmall)
                        if (body.isNotBlank()) Text(body, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardScreen(repository: VaultRepository, refresh: Int) {
    val cards = remember(refresh) {
        repository.ideas("pernyataan").filter { it.body.isNotBlank() }
    }
    var index by remember(cards) { mutableIntStateOf(0) }
    var revealed by remember(cards) { mutableStateOf(false) }
    var knownCount by remember(cards) { mutableIntStateOf(0) }
    var retryCount by remember(cards) { mutableIntStateOf(0) }

    Spacer(Modifier.height(8.dp))
    Text(
        "Latih ingatan dari pernyataan yang sudah memiliki penjelasan.",
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (cards.isEmpty()) {
        Spacer(Modifier.height(12.dp))
        NotebookCard {
            Column(Modifier.padding(16.dp)) {
                Text("Belum ada kartu untuk dipelajari.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("Tambahkan pernyataan beserta penjelasannya di panel Catatan.")
            }
        }
    } else if (index >= cards.size) {
        Spacer(Modifier.height(12.dp))
        NotebookCard {
            Column(Modifier.padding(16.dp)) {
                Text("Latihan selesai", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Sudah hafal: $knownCount")
                Text("Perlu diulang: $retryCount")
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = {
                    index = 0
                    knownCount = 0
                    retryCount = 0
                    revealed = false
                }) {
                    Text("Ulangi latihan")
                }
            }
        }
    } else {
        val card = cards[index]
        Spacer(Modifier.height(8.dp))
        Text("Kartu ${index + 1} dari ${cards.size}", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Apa yang kamu ketahui tentang…", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
                Text(card.title, style = MaterialTheme.typography.titleLarge)
                if (revealed) {
                    Spacer(Modifier.height(16.dp))
                    Text(card.body)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (!revealed) {
            Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Lihat jawaban")
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        retryCount++
                        index++
                        revealed = false
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Perlu diulang")
                }
                Button(
                    onClick = {
                        knownCount++
                        index++
                        revealed = false
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Sudah hafal")
                }
            }
        }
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
    val today = LocalDate.now()
    val monday = today.with(java.time.temporal.WeekFields.ISO.dayOfWeek(), 1)
    val thisWeekEntries = entries.filter { entry ->
        runCatching { LocalDate.parse(entry.date) }.getOrNull()?.let { it >= monday && it <= today } == true
    }
    val weekNumber = today.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear())
    PageColumn(
        title = "Riwayat",
        eyebrow = "Review Mingguan · ${today.get(java.time.temporal.WeekFields.ISO.weekBasedYear())}-W${weekNumber.toString().padStart(2, '0')}",
        subtitle = "Streak aktif ${repository.streak()} hari · ${today.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale("id", "ID")))}"
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            HistoryMetric("Checkpoint", "${stats["checkpoints"] ?: 0}", Modifier.weight(1f))
            HistoryMetric("Pencapaian", "${stats["entries"] ?: 0}", Modifier.weight(1f))
            HistoryMetric("Misi selesai", "${stats["missions"] ?: 0}", Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pencapaian per kategori", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text("Minggu ini", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        NotebookCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                categories.forEach { category ->
                    val count = thisWeekEntries.count { it.category == category }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(category.replaceFirstChar { it.uppercase() }, modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium)
                        Text(count.toString(), style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
        NotebookCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Satu hal paling berkembang minggu ini", style = MaterialTheme.typography.titleSmall)
                Text("Lihat kembali catatan kecil yang sudah kamu kumpulkan.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { generatedReview = repository.writeWeeklyReview().path }) {
                    Text("Buat review mingguan")
                }
                generatedReview?.let { Text("Review tersimpan: $it", style = MaterialTheme.typography.bodySmall) }
            }
        }
        Text("Pencapaian terbaru", style = MaterialTheme.typography.titleMedium)
        if (entries.isEmpty()) Text("Pencapaianmu akan muncul di sini.")
        entries.take(50).forEach { entry ->
            Spacer(Modifier.height(8.dp))
            NotebookCard {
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
private fun HistoryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    NotebookCard(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SettingsScreen(
    repository: VaultRepository,
    onChooseVault: () -> Unit,
    onRequestNotifications: () -> Unit,
    refresh: Int,
    onChanged: () -> Unit,
    onBack: () -> Unit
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
        OutlinedButton(onClick = onBack) { Text("← Kembali ke beranda") }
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
        Text("Untuk sinkronisasi lintas perangkat, pilih folder cloud yang sama di setiap perangkat. LearnLoop menulis file Markdown langsung ke folder tersebut; sinkronisasi dan konflik ditangani oleh penyedia folder cloud.")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onChooseVault) { Text("Pilih folder cloud") }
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
private fun PageColumn(
    title: String,
    eyebrow: String? = null,
    subtitle: String? = null,
    badge: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (eyebrow != null || badge != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        eyebrow?.let {
                            Text(it, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        badge?.let {
                            Surface(shape = androidx.compose.foundation.shape.CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(it, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Text(title, style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (title != "Pengaturan") {
                androidx.compose.material3.IconButton(onClick = LocalOpenSettings.current) {
                    Text("⚙", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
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

private fun sessionDisplayName(session: String): String = when (session) {
    "pagi" -> "Pagi"
    "siang" -> "Siang/Sore"
    else -> "Malam"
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
