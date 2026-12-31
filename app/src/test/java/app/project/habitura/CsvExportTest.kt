package app.project.habitura

import app.project.habitura.domain.model.*
import app.project.habitura.domain.usecase.CsvExport
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CsvExportTest {
    private val day = LocalDate.of(2026, 12, 7)
    private val header = "date,habit,category,note\r\n"

    @Test fun emptyDataHasHeaderOnly() = assertEquals(header, CsvExport.build(HabitData()))

    @Test fun quotesAndFormulasAreEscaped() {
        val data = HabitData(listOf(Habit(id = 1, title = "Baca, \"buku\"", category = "=1+1")), listOf(HabitLog(1, day)))
        assertEquals(header + "2026-12-07,\"Baca, \"\"buku\"\"\",'=1+1,\r\n", CsvExport.build(data))
    }
}
