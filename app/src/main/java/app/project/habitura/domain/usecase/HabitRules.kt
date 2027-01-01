package app.project.habitura.domain.usecase

import app.project.habitura.domain.model.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class Progress(val done: Int, val scheduled: Int) {
    val percent: Int get() = if (scheduled == 0) 0 else done * 100 / scheduled
    operator fun plus(o: Progress) = Progress(done + o.done, scheduled + o.scheduled)
}

data class Streak(val current: Int, val best: Int)

/** Semua aturan jadwal dan statistik. Kotlin murni agar bisa diuji tanpa Android. */
object HabitRules {
    fun weekStart(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun exists(h: Habit, d: LocalDate) =
        d >= h.startDate && (h.endDate == null || d < h.endDate)

    fun isScheduled(h: Habit, d: LocalDate, done: Set<LocalDate>): Boolean {
        if (d in done) return d >= h.startDate
        if (!exists(h, d)) return false
        return when (h.frequency) {
            Frequency.DAILY -> d.dayOfWeek in h.days
            Frequency.WEEKLY -> done.count { it >= weekStart(d) && it < d } < h.weeklyTarget
        }
    }

    fun day(data: HabitData, d: LocalDate): Progress {
        val list = data.habits.filter { isScheduled(it, d, data.datesOf(it.id)) }
        return Progress(list.count { d in data.datesOf(it.id) }, list.size)
    }

    /**
     * Completion rate pada [from]..[to]. Weekly habits are calculated per week:
     * jadwal = target (dibatasi jumlah hari yang tersedia), selesai = maksimal sebanyak jadwal.
     */
    fun period(data: HabitData, from: LocalDate, to: LocalDate): Progress =
        data.habits.fold(Progress(0, 0)) { total, h ->
            val done = data.datesOf(h.id)
            val days = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }
                .filter { exists(h, it) || (it in done && it >= h.startDate) }.toList()
            total + when (h.frequency) {
                Frequency.DAILY -> {
                    val s = days.filter { it.dayOfWeek in h.days || it in done }
                    Progress(s.count { it in done }, s.size)
                }
                Frequency.WEEKLY -> days.groupBy { weekStart(it) }.values.fold(Progress(0, 0)) { p, week ->
                    val target = minOf(h.weeklyTarget, week.size)
                    p + Progress(minOf(week.count { it in done }, target), target)
                }
            }
        }

    /** DAILY: jumlah jadwal berturut-turut. WEEKLY: jumlah minggu berturut-turut yang mencapai target. */
    fun streak(h: Habit, done: Set<LocalDate>, today: LocalDate): Streak {
        val last = h.endDate?.minusDays(1)?.coerceAtMost(today) ?: today
        val results = mutableListOf<Boolean>()
        if (h.frequency == Frequency.DAILY) {
            var d = h.startDate
            while (d <= today) {
                val ok = d in done
                val counts = ok || (d <= last && d.dayOfWeek in h.days)
                // Hari ini yang belum selesai belum dianggap gagal.
                if (counts && (ok || d != today)) results += ok
                d = d.plusDays(1)
            }
        } else {
            var w = weekStart(h.startDate)
            while (w <= last) {
                val ok = done.count { weekStart(it) == w } >= h.weeklyTarget
                val running = w.plusDays(6) >= last
                // Minggu pertama yang tidak penuh dan minggu berjalan tidak dianggap gagal.
                if (ok || (!running && w >= h.startDate)) results += ok
                w = w.plusWeeks(1)
            }
        }
        var best = 0
        var run = 0
        results.forEach { run = if (it) run + 1 else 0; best = maxOf(best, run) }
        return Streak(run, best)
    }
}
