package app.project.habitura.domain.usecase

import app.project.habitura.domain.model.HabitData

/** Riwayat selesai dalam format CSV (RFC 4180), satu baris per catatan. */
object CsvExport {
    fun build(data: HabitData): String {
        val habits = data.habits.associateBy { it.id }
        val rows = data.logs.sortedWith(compareBy({ it.date }, { it.habitId })).mapNotNull { log ->
            habits[log.habitId]?.let { listOf(log.date.toString(), it.title, it.category, log.note.orEmpty()) }
        }
        return (listOf(listOf("date", "habit", "category", "note")) + rows)
            .joinToString("") { row -> row.joinToString(",", postfix = "\r\n") { cell(it) } }
    }

    private fun cell(value: String): String {
        // Cegah spreadsheet menjalankan teks pengguna sebagai rumus.
        val safe = if (value.isNotEmpty() && value[0] in "=+-@\t\r") "'$value" else value
        return if (safe.any { it in ",\"\r\n" }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }
}
