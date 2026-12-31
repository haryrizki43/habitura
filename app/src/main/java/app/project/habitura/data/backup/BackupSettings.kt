package app.project.habitura.data.backup

data class BackupSettings(
    val backupMode: String = "MANUAL",
    val autoBackupUri: String = "",
    val wrappedBK: String = "",
    val wrapIv: String = "",
    val salt: String = "",
    val iterations: Int = BackupCrypto.DEFAULT_ITERATIONS
)
