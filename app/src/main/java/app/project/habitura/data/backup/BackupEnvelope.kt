package app.project.habitura.data.backup

data class BackupEnvelope(
    val version: Int = 1,
    val salt: String,
    val iterations: Int,
    val iv: String,
    val ciphertext: String,
    val check: String
)
