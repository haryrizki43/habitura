package app.project.habitura.ui.habits

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.project.habitura.HabituraApplication
import app.project.habitura.domain.model.*
import app.project.habitura.notification.NotificationHelper

class HabitsViewModel(private val app: HabituraApplication) : ViewModel() {
    private val repo = app.repository
    val data = repo.data.map<HabitData, HabitData?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun save(habit: Habit, onDone: () -> Unit) = viewModelScope.launch {
        val id = repo.save(habit)
        sync(id)
        onDone()
    }

    fun archive(id: Long, archived: Boolean) = viewModelScope.launch { repo.archive(id, archived); sync(id) }

    fun archiveSelected(ids: Set<Long>, archived: Boolean) = viewModelScope.launch {
        repo.archiveBatch(ids.toList(), archived)
        ids.forEach { sync(it) }
    }

    fun delete(id: Long, onDone: () -> Unit) = viewModelScope.launch {
        NotificationHelper.cancel(app, id)
        NotificationHelper.cancelAlarmSession(app, id)
        repo.delete(id)
        onDone()
    }

    fun deleteSelected(ids: Set<Long>, onDone: () -> Unit = {}) = viewModelScope.launch {
        ids.forEach {
            NotificationHelper.cancel(app, it)
            NotificationHelper.cancelAlarmSession(app, it)
        }
        repo.deleteBatch(ids.toList())
        onDone()
    }

    private suspend fun sync(id: Long) {
        val enabled = app.settings.settings.first().notifications
        repo.get(id)?.let {
            if (!enabled || !it.isActive || !it.reminderEnabled || !it.useAlarm) {
                NotificationHelper.cancelAlarmSession(app, id)
            }
            NotificationHelper.schedule(app, it, enabled)
        }
    }
}
