package app.project.habitura.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.project.habitura.domain.model.Frequency
import app.project.habitura.domain.usecase.HabitRules
import app.project.habitura.ui.components.Empty
import app.project.habitura.ui.components.HabitBadge
import app.project.habitura.ui.components.pretty
import app.project.habitura.ui.home.HomeViewModel
import java.time.LocalDate

@Composable
fun StatisticsScreen(vm: HomeViewModel, onOpenHabit: (Long) -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    var monthly by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    val from = if (monthly) today.withDayOfMonth(1) else HabitRules.weekStart(today)
    val p = HabitRules.period(data, from, today)
    val total = data.logs.count { it.date in from..today }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
        Arrangement.spacedBy(12.dp)) {
        Text("Statistik", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Konsistensi tumbuh dari langkah kecil.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !monthly,
                onClick = { monthly = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) { Text("Minggu ini") }
            SegmentedButton(
                selected = monthly,
                onClick = { monthly = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) { Text("Bulan ini") }
        }
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text("Completion rate", style = MaterialTheme.typography.labelMedium)
                        Text(
                            "${p.percent}%",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "${from.pretty("d MMM")} – ${today.pretty("d MMM")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.BarChart, contentDescription = null)
                        }
                    }
                }
                Box(
                    Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))
                ) {
                    Box(
                        Modifier.fillMaxWidth(p.percent.coerceIn(0, 100) / 100f).height(8.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Jadwal selesai", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${p.done} dari ${p.scheduled}", style = MaterialTheme.typography.bodySmall)
                }
            }

        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Jadwal", "${p.scheduled}", Modifier.weight(1f))
            MetricCard("Total catatan", "$total", Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Penyelesaian harian", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("Kali per hari", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val days = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= today }.toList()
        val counts = days.map { d -> data.logs.count { it.date == d } }
        val max = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
        if (counts.sum() == 0) {
            Empty("Belum ada catatan untuk periode ini. Mulai dari satu langkah hari ini.")
        }
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                Modifier.fillMaxWidth().height(176.dp).padding(14.dp).semantics {
                    contentDescription = "Grafik penyelesaian, ${counts.sum()} catatan selama ${days.size} hari"
                },
                Arrangement.spacedBy(6.dp),
                Alignment.Bottom
            ) {
                Column(
                    Modifier.width(22.dp).fillMaxHeight().padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("$max", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${max / 2}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                days.zip(counts).forEach { (date, count) ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!monthly) {
                            Text("$count", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Spacer(Modifier.height(16.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        val barHeight by animateDpAsState(
                            targetValue = (count * 90 / max + 4).dp,
                            animationSpec = tween(durationMillis = 400),
                            label = "statBar"
                        )
                        Box(
                            Modifier.fillMaxWidth().height(barHeight)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                        )
                        Text(
                            if (!monthly) date.pretty("EEE")
                            else if (date.dayOfMonth in setOf(1, 8, 15, 22, 29)) "${date.dayOfMonth}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (monthly) Text("Tanggal 1 sampai ${today.dayOfMonth}", style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Streak habit", style = MaterialTheme.typography.titleMedium)
        }
        if (data.habits.none { it.isActive }) Empty("Statistik muncul setelah ada habit aktif.")
        val activeHabits = data.habits.filter { it.isActive }
        if (activeHabits.isNotEmpty()) {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    activeHabits.forEachIndexed { index, habit ->
                        val streak = HabitRules.streak(habit, data.datesOf(habit.id), today)
                        val unit = if (habit.frequency == Frequency.WEEKLY) "minggu" else "hari"
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 72.dp)
                                .clickable { onOpenHabit(habit.id) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HabitBadge(habit, size = 36.dp)
                            Column(Modifier.weight(1f)) {
                                Text(habit.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Terbaik ${streak.best} $unit",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${streak.current} $unit",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        if (index < activeHabits.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}
