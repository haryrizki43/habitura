package app.project.habitura.domain.usecase

import android.net.Uri
import app.project.habitura.data.repository.BackupManager
import app.project.habitura.domain.repository.HabitRepository
import app.project.habitura.data.preferences.SettingsDataStore

class RestoreDataUseCase(
    private val backupManager: BackupManager,
    private val repository: HabitRepository,
    private val settingsDataStore: SettingsDataStore,
    private val onCancelReminders: (Long) -> Unit,
    private val onRescheduleAll: suspend () -> Unit
) {
    suspend operator fun invoke(uri: Uri, passphrase: CharArray) {
        val (data, dark, notifications) = backupManager.read(uri, passphrase)
        val previous = repository.all().habits
        repository.replaceAll(data)
        previous.forEach { onCancelReminders(it.id) }
        settingsDataStore.setDark(dark)
        settingsDataStore.setNotifications(notifications)
        onRescheduleAll()
    }
}
