package app.project.habitura.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import app.project.habitura.HabituraApplication
import app.project.habitura.data.preferences.Settings
import app.project.habitura.domain.usecase.RestoreDataUseCase
import app.project.habitura.notification.NotificationHelper
import app.project.habitura.data.backup.BackupCrypto
import app.project.habitura.data.backup.KeystoreManager
import app.project.habitura.data.backup.BackupScheduler
import app.project.habitura.data.repository.BackupMode
import app.project.habitura.data.repository.BackupManager
import android.provider.DocumentsContract
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SettingsViewModel(private val app: HabituraApplication) : ViewModel() {
    val settings = app.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())
    val message = MutableStateFlow("")

    fun rememberBackupFolder(treeUri: Uri) = viewModelScope.launch {
        val result = runCatching {
            withContext(Dispatchers.IO) {
                require(treeUri.scheme == "content" && DocumentsContract.isTreeUri(treeUri))
                app.contentResolver.takePersistableUriPermission(
                    treeUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                app.settings.setAutoBackupUri(treeUri.toString())
            }
        }
        if (result.isFailure) {
            message.value = BackupManager.STORAGE_PERMISSION_ERROR
        }
    }

    fun setDark(v: Boolean) = viewModelScope.launch { app.settings.setDark(v) }
    fun setNotifications(v: Boolean) = viewModelScope.launch { app.settings.setNotifications(v); app.rescheduleAll() }
    fun enableAutomaticBackup(treeUri: Uri, passphrase: CharArray) = viewModelScope.launch {
        val result = runCatching {
            withContext(Dispatchers.IO) {
                app.contentResolver.takePersistableUriPermission(
                    treeUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
                val bk = BackupCrypto.deriveKey(passphrase, salt, BackupCrypto.DEFAULT_ITERATIONS)
                val wrapped = KeystoreManager.wrap(bk)
                app.settings.enableAutomaticBackup(
                    treeUri.toString(),
                    wrapped.bytes,
                    wrapped.iv,
                    salt,
                    BackupCrypto.DEFAULT_ITERATIONS
                )
                BackupScheduler.schedule(app)
            }
        }
        if (result.isSuccess) {
            message.value = "Backup: Automatic aktif."
        } else {
            app.settings.setManualBackupMode()
            BackupScheduler.cancel(app)
            message.value = "Gagal mengaktifkan backup otomatis. Coba lagi."
        }
    }

    fun disableAutomaticBackup() = viewModelScope.launch {
        app.settings.setManualBackupMode()
        BackupScheduler.cancel(app)
        message.value = "Backup: Manual aktif."
    }

    fun backupNow(treeUri: Uri, passphrase: CharArray) = viewModelScope.launch {
        val result = runCatching {
            withContext(Dispatchers.IO) {
                val s = app.settings.settings.first()
                val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
                val iterations = BackupCrypto.DEFAULT_ITERATIONS
                val bk = BackupCrypto.deriveKey(passphrase, salt, iterations)
                app.backup.createBackup(
                    bk,
                    BackupMode.MANUAL,
                    salt,
                    iterations,
                    app.repository.all(),
                    s.darkTheme,
                    s.notifications,
                    treeUri
                )
            }
        }
        message.value = if (result.isSuccess) {
            "Backup manual berhasil disimpan."
        } else {
            BackupManager.STORAGE_PERMISSION_ERROR
        }
    }

    fun backup(uri: Uri, passphrase: CharArray) = viewModelScope.launch {
        message.value = runCatching {
            val s = app.settings.settings.first()
            app.backup.write(uri, app.repository.all(), s.darkTheme, s.notifications, passphrase)
        }.fold({ "Backup berhasil disimpan." }, { "Backup gagal. ${it.localizedMessage}" })
    }

    fun exportCsv(uri: Uri) = viewModelScope.launch {
        message.value = runCatching { app.backup.writeCsv(uri, app.repository.all()) }
            .fold({ "CSV berhasil disimpan." }, { "Ekspor gagal. Coba lokasi lain." })
    }

    /** Mengganti seluruh data dalam satu transaksi. */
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
