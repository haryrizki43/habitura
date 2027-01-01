package app.project.habitura.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.project.habitura.domain.model.Habit
import app.project.habitura.domain.usecase.HabitRules
import app.project.habitura.notification.NotificationHelper
import app.project.habitura.ui.components.Empty
import app.project.habitura.ui.components.pretty
import app.project.habitura.ui.components.targetText
import java.time.LocalDate

@Composable
fun HomeScreen(vm: HomeViewModel, onAdd: () -> Unit, onOpen: (Long) -> Unit, onSettings: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var today by remember { mutableStateOf(LocalDate.now()) }
    var showNameDialog by remember { mutableStateOf(false) }
    var editedName by remember { mutableStateOf("") }
    LifecycleResumeEffect(Unit) { today = LocalDate.now(); onPauseOrDispose { } }
    val progress = HabitRules.day(data, today)
    val list = data.habits.filter { HabitRules.isScheduled(it, today, data.datesOf(it.id)) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Hai ${settings.userName}.",
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1
                            )
                            IconButton(
                                onClick = {
                                    editedName = settings.userName
                                    showNameDialog = true
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Ubah nama pengguna")
                            }
                        }
                        Text(
                            today.pretty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onSettings, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan")
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Assignment,
                        contentDescription = "Progres habit",
                        modifier = Modifier.size(88.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (progress.scheduled == 0) "—" else "${progress.done}/${progress.scheduled}",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 56.sp,
                                lineHeight = 60.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            if (progress.scheduled > 0 && progress.done == progress.scheduled) {
                                "Semua selesai hari ini."
                            } else {
                                "Hari ini dimulai."
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${progress.scheduled} habit hari ini",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Tetap pelan-pelan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (list.isEmpty()) {
                item {
                    Empty(
                        if (data.habits.isEmpty()) "Mulai dari satu habit kecil."
                        else "Belum ada habit yang dijadwalkan hari ini."
                    )
                }
            } else {
                itemsIndexed(list, key = { _, habit -> habit.id }) { index, habit ->
                    HomeHabitRow(
                        habit = habit,
                        done = today in data.datesOf(habit.id),
                        onOpen = { onOpen(habit.id) },
                        onToggle = { done -> vm.toggle(habit.id, today, done) }
                    )
                    if (index < list.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 52.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
        Button(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp).height(56.dp),
            shape = CircleShape
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Tambah habit", style = MaterialTheme.typography.labelLarge)
        }
    }

    val context = LocalContext.current
    var showBatteryPrompt by remember { mutableStateOf(false) }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Ubah nama pengguna") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("Nama pengguna") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.setUserName(editedName.trim())
                        showNameDialog = false
                    },
                    enabled = editedName.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Batal") }
            }
        )
    }

    LaunchedEffect(Unit) {
        if (!NotificationHelper.isIgnoringBatteryOptimizations(context)) {
            showBatteryPrompt = true
        }
    }

    if (showBatteryPrompt) {
        AlertDialog(
            onDismissRequest = { showBatteryPrompt = false },
            title = { Text("Optimasi Pengingat Latar Belakang") },
            text = {
                Text(
                    "Agar notifikasi dan alarm habit tetap berbunyi saat aplikasi ditutup, izinkan Habitura berjalan tanpa pembatasan baterai."
                )
            },
            confirmButton = {
                TextButton({
                    showBatteryPrompt = false
                    NotificationHelper.requestIgnoreBatteryOptimization(context)
                }) { Text("Buka Pengaturan") }
            },
            dismissButton = {
                TextButton({ showBatteryPrompt = false }) { Text("Nanti Saja") }
            }
        )
    }
}

@Composable
private fun HomeHabitRow(
    habit: Habit,
    done: Boolean,
    onOpen: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val reminder = if (habit.reminderEnabled) {
        "Berikutnya · %02d.%02d".format(habit.reminderHour, habit.reminderMinute)
    } else null
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Checkbox(
                checked = done,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics {
                    contentDescription = "Tandai ${habit.title} selesai"
                    stateDescription = if (done) "Selesai" else "Belum selesai"
                }
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(habit.title, style = MaterialTheme.typography.titleSmall)
            if (reminder != null) {
                Text(reminder, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (done) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.Check, null, modifier = Modifier.size(14.dp))
                    Text("Selesai", style = MaterialTheme.typography.labelSmall)
                }
            }
        } else {
            habit.targetText()?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
