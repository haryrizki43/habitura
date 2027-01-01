package app.project.kel1.domain.usecase

import android.net.Uri
import app.project.kel1.data.repository.BackupManager
import app.project.kel1.data.repository.BackupMode
import app.project.kel1.domain.model.HabitData
import javax.crypto.SecretKey

class CreateBackupUseCase(private val backupManager: BackupManager) {
    suspend operator fun invoke(
        bk: SecretKey,
        mode: BackupMode,
        envelopeSalt: ByteArray,
        iterations: Int,
        data: HabitData,
        dark: Boolean,
        notifications: Boolean,
        treeUri: Uri
    ) = backupManager.createBackup(
        bk, mode, envelopeSalt, iterations, data, dark, notifications, treeUri
    )
}
