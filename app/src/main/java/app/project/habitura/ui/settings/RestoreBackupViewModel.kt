package app.project.habitura.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import app.project.habitura.HabituraApplication
import app.project.habitura.domain.usecase.RestoreDataUseCase
import app.project.habitura.notification.NotificationHelper

class RestoreBackupViewModel(private val app: HabituraApplication) : ViewModel() {
    val message = MutableStateFlow("")

    fun backup(uri: Uri, passphrase: CharArray) = viewModelScope.launch {
        message.value = runCatching {
            val s = app.settings.settings.first()
            app.backup.write(uri, app.repository.all(), s.darkTheme, s.notifications, passphrase)
        }.fold({ "Backup berhasil disimpan." }, { "Backup gagal. ${it.localizedMessage}" })
    }

    fun restore(uri: Uri, passphrase: CharArray) = viewModelScope.launch {
        message.value = runCatching {
            val useCase = RestoreDataUseCase(
                backupManager = app.backup,
                repository = app.repository,
                settingsDataStore = app.settings,
                onCancelReminders = { NotificationHelper.cancel(app, it) },
                onRescheduleAll = { app.rescheduleAll() }
            )
            useCase(uri, passphrase)
        }.fold({ "Data berhasil dipulihkan." }, { "Berkas rusak, passphrase salah, atau tidak kompatibel. Data tidak diubah." })
    }
}
