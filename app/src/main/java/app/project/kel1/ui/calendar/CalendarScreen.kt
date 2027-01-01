package app.project.kel1.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.project.kel1.domain.model.Habit
import app.project.kel1.domain.model.HabitData
import app.project.kel1.domain.usecase.HabitRules
import app.project.kel1.ui.components.Empty
import app.project.kel1.ui.components.HabitBadge
import app.project.kel1.ui.components.pretty
import app.project.kel1.ui.components.targetText
import app.project.kel1.ui.home.HomeViewModel
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(vm: HomeViewModel, onOpen: (Long) -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = YearMonth.parse(monthText)
    val marked = data.logs.map { it.date }.toSet()
    val list = data.habits.filter { HabitRules.isScheduled(it, selected, data.datesOf(it.id)) }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Kalender", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Lihat langkahmu dari hari ke hari.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        monthText = YearMonth.now().toString()
                        vm.select(LocalDate.now())
                    },
                    modifier = Modifier.size(48.dp)
                ) { Icon(Icons.Outlined.CalendarMonth, "Pilih tanggal") }
            }
        }
        item {
            CalendarGrid(
                month = month,
                selected = selected,
                data = data,
                marked = marked,
                onSelect = vm::select,
                onPreviousMonth = {
                    val previous = month.minusMonths(1)
                    monthText = previous.toString()
                    vm.select(previous.atDay(selected.dayOfMonth.coerceAtMost(previous.lengthOfMonth())))
                },
                onNextMonth = {
                    val next = month.plusMonths(1)
                    monthText = next.toString()
                    vm.select(next.atDay(selected.dayOfMonth.coerceAtMost(next.lengthOfMonth())))
                }
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegendStatus(Icons.Outlined.Check, "Selesai", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                LegendStatus(
                    Icons.Outlined.RadioButtonUnchecked,
                    "Terjadwal",
                    MaterialTheme.colorScheme.primary,
                    Modifier.weight(1f)
                )
                LegendStatus(Icons.Outlined.Remove, "Belum selesai", MaterialTheme.colorScheme.error, Modifier.weight(1f))
            }
        }
        item {
            val progress = HabitRules.day(data, selected)
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(selected.pretty("EEEE, d MMMM"), style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${progress.done} dari ${progress.scheduled} habit selesai",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = {
                    monthText = YearMonth.now().toString()
                    vm.select(LocalDate.now())
                }) {
                    Text("Hari ini")
                    Icon(Icons.Outlined.ArrowForward, null, modifier = Modifier.padding(start = 4.dp).size(16.dp))
                }
            }
        }
        if (list.isEmpty()) {
            item {
                Empty(
                    if (selected !in marked) "Belum ada riwayat pada tanggal ini."
                    else "Tidak ada jadwal pada tanggal ini."
                )
            }
        } else {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(horizontal = 12.dp)) {
                        list.forEachIndexed { index, habit ->
                            val done = selected in data.datesOf(habit.id)
                            val future = selected > LocalDate.now()
                            CalendarHabitRow(
                                habit = habit,
                                date = selected,
                                done = done,
                                future = future,
                                onOpen = { onOpen(habit.id) },
                                onToggle = { vm.toggle(habit.id, selected, it) }
                            )
                            if (index < list.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "Pilih tanggal lampau untuk melihat atau mengubah catatan.",
                    modifier = Modifier.padding(vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CalendarGrid(
    month: YearMonth,
    selected: LocalDate,
    data: HabitData,
    marked: Set<LocalDate>,
    onSelect: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onPreviousMonth, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.ChevronLeft, "Bulan sebelumnya")
                }
                Text(
                    month.atDay(1).pretty("MMMM yyyy"),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                IconButton(onNextMonth, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.ChevronRight, "Bulan berikutnya")
                }
            }
            Row {
                listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab").forEach { day ->
                    Box(Modifier.weight(1f).heightIn(min = 32.dp), Alignment.Center) {
                        Text(day, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            val cells: List<LocalDate?> = List(month.atDay(1).dayOfWeek.value % 7) { null } +
                (1..month.lengthOfMonth()).map(month::atDay)
            cells.chunked(7).forEach { week ->
                Row {
                    (0..6).forEach { index ->
                        val date = week.getOrNull(index)
                        Box(Modifier.weight(1f).height(48.dp), Alignment.Center) {
                            if (date != null) {
                                CalendarDay(
                                    date = date,
                                    selected = date == selected,
                                    data = data,
                                    hasLog = date in marked,
                                    onSelect = onSelect
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    date: LocalDate,
    selected: Boolean,
    data: HabitData,
    hasLog: Boolean,
    onSelect: (LocalDate) -> Unit,
) {
    val progress = HabitRules.day(data, date)
    val done = hasLog && (progress.scheduled == 0 || progress.done >= progress.scheduled)
    val missed = !done && date <= LocalDate.now() &&
        progress.scheduled > progress.done && progress.scheduled > 0
    val scheduled = date > LocalDate.now() && progress.scheduled > 0
    val status = when {
        done -> "Selesai"
        missed -> "Belum selesai"
        scheduled -> "Terjadwal"
        else -> "Tidak ada jadwal"
    }
    val colors = MaterialTheme.colorScheme
    val background = when {
        selected -> colors.primary
        done -> colors.tertiaryContainer
        missed -> colors.errorContainer
        scheduled -> colors.secondaryContainer
        else -> Color.Transparent
    }
    val foreground = when {
        selected -> colors.onPrimary
        done -> colors.onTertiaryContainer
        missed -> colors.onErrorContainer
        scheduled -> colors.onSecondaryContainer
        else -> colors.onSurface
    }

    Box(
        Modifier
            .fillMaxSize()
            .padding(2.dp)
            .clip(CircleShape)
            .background(background)
            .then(
                if (date == LocalDate.now()) Modifier.border(2.dp, colors.primary, CircleShape)
                else Modifier
            )
            .clickable(onClick = { onSelect(date) })
            .semantics {
                role = Role.Button
                contentDescription = "${date.pretty()}, $status"
            },
        Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("${date.dayOfMonth}", style = MaterialTheme.typography.labelMedium, color = foreground)
            when {
                done -> Icon(Icons.Outlined.Check, null, modifier = Modifier.size(14.dp), tint = foreground)
                missed -> Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(14.dp), tint = foreground)
                scheduled -> Box(
                    Modifier.padding(top = 2.dp).size(5.dp).background(foreground, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun CalendarHabitRow(
    habit: Habit,
    date: LocalDate,
    done: Boolean,
    future: Boolean,
    onOpen: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val status = when {
        future -> "Terjadwal"
        done -> "Selesai"
        else -> "Belum selesai"
    }
    val statusColor = when {
        future -> MaterialTheme.colorScheme.primary
        done -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 78.dp).clickable(onClick = onOpen).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HabitBadge(habit, size = 38.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(habit.title, style = MaterialTheme.typography.titleSmall)
            Text(
                habit.targetText() ?: habit.category,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            modifier = Modifier
                .clickable(
                    enabled = !future,
                    role = Role.Button,
                    onClick = { onToggle(!done) }
                )
                .semantics {
                    contentDescription = "${habit.title}, $status, ${date.pretty()}"
                },
            shape = CircleShape,
            color = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
            border = if (done) null else androidx.compose.foundation.BorderStroke(
                1.dp,
                if (future) MaterialTheme.colorScheme.outlineVariant else statusColor
            )
        ) {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    when {
                        done -> Icons.Outlined.Check
                        future -> Icons.Outlined.RadioButtonUnchecked
                        else -> Icons.Outlined.Remove
                    },
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (done) MaterialTheme.colorScheme.onSecondary else statusColor
                )
                Text(
                    status,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (done) MaterialTheme.colorScheme.onSecondary else statusColor
                )
            }
        }
    }
}

@Composable
private fun LegendStatus(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = color)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
