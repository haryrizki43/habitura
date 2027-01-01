@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
)
package app.project.kel1.ui.habits

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.project.kel1.domain.model.*
import app.project.kel1.domain.usecase.HabitRules
import app.project.kel1.ui.components.*
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle

private fun Habit.schedule() = if (frequency == Frequency.WEEKLY) "$weeklyTarget kali per minggu"
    else if (days.size == 7) "Setiap hari"
    else days.sorted().joinToString { it.getDisplayName(TextStyle.SHORT, ID) }

@Composable
fun TopRow(title: String, onBack: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    IconButton(onBack, modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.ArrowBack, "Kembali") }
    Text(
        title,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Medium
        ),
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
fun HabitListScreen(vm: HabitsViewModel, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    var archived by rememberSaveable { mutableStateOf(false) }
    var isSelectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(setOf<Long>()) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val list = data?.habits.orEmpty().filter { it.isActive != archived }
    val allSelected = list.isNotEmpty() && list.all { it.id in selectedIds }

    Column(Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (isSelectionMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({
                        isSelectionMode = false
                        selectedIds = emptySet()
                    }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Close, "Batal")
                    }
                    Text("${selectedIds.size} dipilih", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton({
                        selectedIds = if (allSelected) emptySet() else list.map { it.id }.toSet()
                    }) {
                        Text(if (allSelected) "Batal pilih" else "Pilih semua")
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Habits", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    if (list.isNotEmpty()) {
                        IconButton({ isSelectionMode = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Checklist, "Pilih beberapa")
                        }
                    }
                }
                Text(
                    "Ritme yang kamu bangun.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !archived,
                    onClick = {
                        archived = false
                        selectedIds = emptySet()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("Aktif · ${data?.habits.orEmpty().count { it.isActive }}") }
                SegmentedButton(
                    selected = archived,
                    onClick = {
                        archived = true
                        selectedIds = emptySet()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("Arsip · ${data?.habits.orEmpty().count { !it.isActive }}") }
            }
        }
        item {
            Text(
                "${list.size} habit ${if (archived) "di arsip" else "aktif"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (list.isEmpty()) item {
            if (archived) {
                Empty("Arsip masih kosong.")
            } else {
                Empty("Belum ada habit. Mulai dari satu habit kecil.")
            }
        }
        items(list, key = { it.id }) { h ->
            val isSelected = if (isSelectionMode) h.id in selectedIds else null
            HabitCard(
                habit = h,
                done = null,
                subtitle = h.schedule(),
                onClick = {
                    if (isSelectionMode) {
                        selectedIds = if (h.id in selectedIds) selectedIds - h.id else selectedIds + h.id
                    } else {
                        onOpen(h.id)
                    }
                },
                isSelected = isSelected,
                onLongClick = {
                    if (!isSelectionMode) {
                        isSelectionMode = true
                        selectedIds = setOf(h.id)
                    }
                }
            )
        }
    }
    if (isSelectionMode && selectedIds.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                Modifier.padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        vm.archiveSelected(selectedIds, !archived)
                        isSelectionMode = false
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (archived) "Aktifkan (${selectedIds.size})" else "Arsipkan (${selectedIds.size})")
                }
                Button(
                    onClick = { showDeleteConfirmDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Hapus (${selectedIds.size})")
                }
            }
        }
    } else if (!isSelectionMode && !archived) {
        Button(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp).height(56.dp),
            shape = CircleShape
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Tambah habit")
        }
    }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            confirmButton = {
                TextButton({
                    vm.deleteSelected(selectedIds)
                    isSelectionMode = false
                    selectedIds = emptySet()
                    showDeleteConfirmDialog = false
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton({ showDeleteConfirmDialog = false }) { Text("Batal") }
            },
            title = { Text("Hapus ${selectedIds.size} habit?") },
            text = { Text("Habit yang dipilih dan seluruh riwayatnya akan dihapus secara permanen. Gunakan arsip bila ingin menyimpan riwayat.") }
        )
    }
}

@Composable
fun HabitDetailScreen(
    vm: HabitsViewModel,
    id: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCalendar: () -> Unit,
) {
    val data by vm.data.collectAsStateWithLifecycle()
    val h = data?.habits?.find { it.id == id } ?: return
    val done = data!!.datesOf(id)
    val streak = HabitRules.streak(h, done, LocalDate.now())
    val unit = if (h.frequency == Frequency.WEEKLY) "minggu" else "jadwal"
    var confirm by remember { mutableStateOf(false) }
    val createdDate = h.createdAt.takeIf { it > 0L }?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
    }
    val reminderText = when {
        !h.reminderEnabled -> "Mati"
        h.useAlarm -> "%02d.%02d · Alarm suara".format(h.reminderHour, h.reminderMinute)
        else -> "%02d.%02d · Notifikasi biasa".format(h.reminderHour, h.reminderMinute)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopRow("Detail habit", onBack)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HabitBadge(h, size = 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(h.title, style = MaterialTheme.typography.titleLarge)
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary) {
                        Text(
                            h.category,
                            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
                Text(
                    buildList {
                        add(if (h.frequency == Frequency.WEEKLY) "Target mingguan" else "Habit harian")
                        createdDate?.let { add("dibuat ${it.pretty("d MMMM")}") }
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (h.description.isNotBlank()) {
            Text(
                h.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DetailStatCard("Streak saat ini", streak.current.toString(), unit, Modifier.weight(1f), showFlame = true)
            DetailStatCard("Streak terbaik", streak.best.toString(), unit, Modifier.weight(1f))
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Jadwal & target", style = MaterialTheme.typography.titleMedium)
                DetailInfoRow(Icons.Outlined.CalendarMonth, "Frekuensi", h.schedule())
                h.targetText()?.let { DetailInfoRow(Icons.Outlined.Flag, "Target", it) }
                DetailInfoRow(Icons.Outlined.Notifications, "Pengingat", reminderText)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Riwayat terakhir", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${done.size.coerceAtMost(15)} catatan selesai",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onCalendar, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Kalender")
                Icon(Icons.Outlined.ArrowOutward, null, modifier = Modifier.padding(start = 4.dp).size(16.dp))
            }
        }
        if (done.isEmpty()) {
            Empty("Belum ada catatan selesai.")
        } else {
            Card(
                modifier = Modifier.fillMaxWidth().height(220.dp),
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
                ) {
                    done.sortedDescending().take(15).forEachIndexed { index, date ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 44.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (date == LocalDate.now()) "${date.pretty("d MMM")} · Hari ini"
                                else date.pretty("d MMM"),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp))
                            Text(
                                "Selesai",
                                modifier = Modifier.padding(start = 6.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (index < done.size.coerceAtMost(15) - 1) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (h.isActive) {
                Button(onEdit, Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Edit, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Edit habit")
                }
            }
            OutlinedButton(
                onClick = { vm.archive(id, h.isActive) },
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.Archive, if (h.isActive) "Arsipkan habit" else "Aktifkan habit")
                if (!h.isActive) Text("Aktifkan", Modifier.padding(start = 6.dp))
            }
        }
        TextButton({ confirm = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Hapus permanen", color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirm) AlertDialog({ confirm = false },
        confirmButton = { TextButton({ confirm = false; vm.delete(id, onBack) }) { Text("Hapus") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Batal") } },
        title = { Text("Hapus habit?") },
        text = { Text("Seluruh riwayat habit ini akan dihapus. Habit tidak bisa dikembalikan. Gunakan arsip bila ingin menyimpan riwayat.") })
}

@Composable
private fun DetailStatCard(
    title: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    showFlame: Boolean = false,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showFlame) Icon(Icons.Outlined.LocalFireDepartment, null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(value, style = MaterialTheme.typography.titleLarge)
                Text(unit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DetailInfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun HabitFormScreen(vm: HabitsViewModel, id: Long, onBack: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val loaded = data ?: return
    val old = loaded.habits.find { it.id == id } ?: Habit(title = "")
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf(old.title) }
    var titleTouched by rememberSaveable { mutableStateOf(false) }
    var desc by rememberSaveable { mutableStateOf(old.description) }
    var category by rememberSaveable { mutableStateOf(old.category) }
    var icon by rememberSaveable { mutableStateOf(old.icon) }
    var color by rememberSaveable { mutableStateOf(old.color) }
    var weekly by rememberSaveable { mutableStateOf(old.frequency == Frequency.WEEKLY) }
    var days by rememberSaveable { mutableStateOf(old.days.joinToString("") { "${it.value}" }) }
    var target by rememberSaveable { mutableStateOf(old.weeklyTarget) }
    var value by rememberSaveable { mutableStateOf(old.targetValue?.toString().orEmpty()) }
    var unit by rememberSaveable { mutableStateOf(old.targetUnit) }
    var remind by rememberSaveable { mutableStateOf(old.reminderEnabled) }
    var hour by rememberSaveable { mutableStateOf(old.reminderHour) }
    var minute by rememberSaveable { mutableStateOf(old.reminderMinute) }
    var useAlarm by rememberSaveable { mutableStateOf(old.useAlarm) }
    var vibrate by rememberSaveable { mutableStateOf(old.vibrateEnabled) }
    var soundUri by rememberSaveable { mutableStateOf(old.alarmSoundUri) }
    var saving by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val soundPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) {
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            soundUri = uri?.toString().orEmpty()
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()).imePadding().padding(20.dp), Arrangement.spacedBy(12.dp)) {
        TopRow(if (id == 0L) "Habit baru" else "Edit habit", onBack)
        val full = Modifier.fillMaxWidth()
        OutlinedTextField(
            title,
            {
                title = it
                titleTouched = true
            },
            full,
            label = { Text("Nama") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            isError = titleTouched && title.trim().isBlank(),
            supportingText = if (titleTouched && title.trim().isBlank()) {
                { Text("Nama habit wajib diisi.") }
            } else null
        )
        OutlinedTextField(desc, { desc = it }, full, label = { Text("Deskripsi (opsional)") },
            shape = RoundedCornerShape(12.dp))
        OutlinedTextField(category, { category = it }, full, label = { Text("Kategori") }, singleLine = true,
            shape = RoundedCornerShape(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            habitIcons.forEach { (key, image) ->
                FilledIconToggleButton(icon == key, { icon = key }) { Icon(image, "Ikon $key") }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            habitColors.forEach { c ->
                Box(Modifier.size(48.dp).clip(CircleShape).background(hex(c))
                    .border(if (color == c) 4.dp else 0.dp, if (color == c) MaterialTheme.colorScheme.onBackground else hex(c), CircleShape)
                    .clickable { color = c })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!weekly, { weekly = false }, { Text("Hari tertentu") })
            FilterChip(weekly, { weekly = true }, { Text("Target mingguan") })
        }
        if (weekly) {
            Text("Target: $target kali per minggu")
            Slider(target.toFloat(), { target = it.toInt() }, valueRange = 1f..7f, steps = 5)
            Text("Hari pengingat")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DayOfWeek.entries.forEach { d ->
                val k = "${d.value}"
                FilterChip(k in days, { days = if (k in days) days.replace(k, "") else days + k },
                    { Text(d.getDisplayName(TextStyle.SHORT, ID)) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value, { value = it.filter(Char::isDigit).take(5) }, Modifier.weight(1f),
                label = { Text("Target") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp))
            OutlinedTextField(unit, { unit = it }, Modifier.weight(1f), label = { Text("Satuan") }, singleLine = true,
                shape = RoundedCornerShape(12.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pengingat", Modifier.weight(1f))
            Switch(remind, {
                remind = it
                if (it && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            })
        }
        if (remind) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton({
                    TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                }, Modifier.fillMaxWidth()) { Text("Jam %02d.%02d".format(hour, minute)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bunyikan Alarm Suara", Modifier.weight(1f))
                Switch(useAlarm, { useAlarm = it })
            }
            if (useAlarm) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Getar", Modifier.weight(1f))
                    Switch(vibrate, { vibrate = it })
                }
                val soundName = remember(soundUri) {
                    if (soundUri.isBlank()) "Default Sistem"
                    else runCatching {
                        RingtoneManager.getRingtone(context, Uri.parse(soundUri))?.getTitle(context)
                    }.getOrNull() ?: "Suara Kustom"
                }
                OutlinedButton({
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Pilih Suara Alarm")
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        if (soundUri.isNotBlank()) {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(soundUri))
                        }
                    }
                    soundPicker.launch(intent)
                }, Modifier.fillMaxWidth()) {
                    Text("Suara Alarm: $soundName")
                }
            }
        }
        Button({
            saving = true
            vm.save(old.copy(
                title = title.trim(), description = desc.trim(), category = category.trim().ifBlank { "Umum" },
                icon = icon, color = color, frequency = if (weekly) Frequency.WEEKLY else Frequency.DAILY,
                days = days.map { DayOfWeek.of(it.digitToInt()) }.toSet(), weeklyTarget = target,
                targetValue = value.toIntOrNull(), targetUnit = unit.trim(), reminderEnabled = remind,
                reminderHour = hour, reminderMinute = minute, useAlarm = useAlarm,
                vibrateEnabled = vibrate, alarmSoundUri = soundUri,
            ), onBack)
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !saving && title.isNotBlank() && (days.isNotEmpty() || (weekly && !remind))) {
            Text("Simpan habit")
        }
    }
}
