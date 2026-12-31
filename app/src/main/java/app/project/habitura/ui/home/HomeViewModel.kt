package app.project.habitura.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.project.habitura.HabituraApplication
import app.project.habitura.domain.model.HabitData
import app.project.habitura.domain.repository.HabitRepository
import app.project.habitura.notification.NotificationHelper
import app.project.habitura.data.preferences.Settings
import java.time.LocalDate

/** Dipakai Home dan Calendar: data + tanggal terpilih. */
class HomeViewModel(private val app: HabituraApplication) : ViewModel() {
    private val repo: HabitRepository = app.repository
    val data = repo.data.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HabitData())
    val settings = app.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())
    val selected = MutableStateFlow(LocalDate.now())
    fun select(d: LocalDate) { selected.value = d }
    fun setUserName(name: String) = viewModelScope.launch { app.settings.setUserName(name) }
    fun toggle(id: Long, date: LocalDate, done: Boolean) {
        if (date <= LocalDate.now()) viewModelScope.launch {
            repo.setDone(id, date, done)
            if (done && date == LocalDate.now()) NotificationHelper.cancelIgnoredReminder(app, id)
        }
    }
}
