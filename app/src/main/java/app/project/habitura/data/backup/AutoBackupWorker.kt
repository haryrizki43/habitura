package app.project.habitura.data.backup

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.project.habitura.HabituraApplication
import app.project.habitura.data.preferences.SettingsDataStore
import app.project.habitura.data.repository.BackupMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class AutoBackupWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? HabituraApplication
            ?: return@withContext Result.failure()
        val settings = app.settings.settings.first()
        if (settings.backupMode != "AUTO" ||
            settings.autoBackupUri.isBlank() ||
            settings.wrappedBk.isEmpty() ||
            settings.wrapIv.isEmpty()
        ) {
            return@withContext Result.success()
        }

        runCatching {
            if (settings.backupSalt.isEmpty()) return@runCatching
            val bk = KeystoreManager.unwrap(settings.wrappedBk, settings.wrapIv)
            val treeUri = Uri.parse(settings.autoBackupUri)
            val data = app.repository.all()
            app.backup.createBackup(
                bk,
                BackupMode.AUTO,
                settings.backupSalt,
                settings.backupIterations,
                data,
                settings.darkTheme,
                settings.notifications,
                treeUri
            )
        }.fold({ Result.success() }, { Result.retry() })
    }
}
