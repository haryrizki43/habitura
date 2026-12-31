package app.project.habitura.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

data class Settings(
    val darkTheme: Boolean = false,
    val notifications: Boolean = true,
    val onboarded: Boolean = false,
    val userName: String = "",
    val backupMode: String = "MANUAL",
    val autoBackupUri: String = "",
    val wrappedBk: ByteArray = ByteArray(0),
    val wrapIv: ByteArray = ByteArray(0),
    val backupSalt: ByteArray = ByteArray(0),
    val backupIterations: Int = 100_000,
)

class SettingsDataStore(private val context: Context) {
    private val dark = booleanPreferencesKey("dark")
    private val notif = booleanPreferencesKey("notifications")
    private val onboard = booleanPreferencesKey("onboarded")
    private val userName = stringPreferencesKey("user_name")
    private val backupMode = stringPreferencesKey("backup_mode")
    private val autoBackupUri = stringPreferencesKey("auto_backup_uri")
    private val wrappedBk = byteArrayPreferencesKey("wrapped_backup_key")
    private val wrapIv = byteArrayPreferencesKey("backup_wrap_iv")
    private val backupSalt = byteArrayPreferencesKey("backup_salt")
    private val backupIterations = intPreferencesKey("backup_iterations")

    val settings = context.store.data.map {
        Settings(
            darkTheme = it[dark] ?: false,
            notifications = it[notif] ?: true,
            onboarded = it[onboard] ?: false,
            userName = it[userName] ?: "",
            backupMode = it[backupMode] ?: "MANUAL",
            autoBackupUri = it[autoBackupUri] ?: "",
            wrappedBk = it[wrappedBk] ?: ByteArray(0),
            wrapIv = it[wrapIv] ?: ByteArray(0),
            backupSalt = it[backupSalt] ?: ByteArray(0),
            backupIterations = it[backupIterations] ?: 100_000,
        )
    }

    suspend fun setDark(v: Boolean) { context.store.edit { it[dark] = v } }
    suspend fun setNotifications(v: Boolean) { context.store.edit { it[notif] = v } }
    suspend fun setOnboarded() { context.store.edit { it[onboard] = true } }
    suspend fun setUserName(v: String) { context.store.edit { it[userName] = v.trim() } }
    suspend fun setAutoBackupUri(v: String) { context.store.edit { it[autoBackupUri] = v } }
    suspend fun enableAutomaticBackup(
        uri: String,
        wrappedBk: ByteArray,
        wrapIv: ByteArray,
        salt: ByteArray,
        iterations: Int
    ) {
        context.store.edit {
            it[backupMode] = "AUTO"
            it[autoBackupUri] = uri
            it[this@SettingsDataStore.wrappedBk] = wrappedBk
            it[this@SettingsDataStore.wrapIv] = wrapIv
            it[backupSalt] = salt
            it[backupIterations] = iterations
        }
    }
    suspend fun setManualBackupMode() {
        context.store.edit {
            it[backupMode] = "MANUAL"
            it[wrappedBk] = ByteArray(0)
            it[wrapIv] = ByteArray(0)
            it[backupSalt] = ByteArray(0)
        }
    }
}
