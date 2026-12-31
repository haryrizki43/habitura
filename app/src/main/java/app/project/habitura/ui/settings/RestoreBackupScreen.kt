package app.project.habitura.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.project.habitura.ui.habits.TopRow

@Composable
fun RestoreBackupScreen(vm: RestoreBackupViewModel, onBack: () -> Unit) {
    val message by vm.message.collectAsStateWithLifecycle()
    var backupUri by remember { mutableStateOf<Uri?>(null) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var passphrase by remember { mutableStateOf("") }

    val create = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        uri?.let {
            backupUri = it
            passphrase = ""
        }
    }
    val open = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        uri?.let {
            restoreUri = it
            passphrase = ""
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
        TopRow("Backup & Restore Terenkripsi", onBack)
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Cadangan pribadi", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Backup dan restore dilakukan dengan passphrase. Data tidak dikirim ke server.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    { create.launch("habitura-backup.json") },
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Buat backup terenkripsi") }
                OutlinedButton(
                    { open.launch(arrayOf("application/json", "application/octet-stream")) },
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Restore dari backup") }
            }
        }
        if (message.isNotEmpty()) {
            Text(message, color = MaterialTheme.colorScheme.primary)
        }
    }

    if (backupUri != null || restoreUri != null) {
        val isBackup = backupUri != null
        AlertDialog(
            onDismissRequest = {
                backupUri = null
                restoreUri = null
            },
            shape = RoundedCornerShape(26.dp),
            title = { Text(if (isBackup) "Masukkan Passphrase untuk Backup" else "Masukkan Passphrase untuk Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isBackup) "Buat passphrase untuk mengenkripsi file backup Anda." else "Masukkan passphrase untuk mendekripsi file backup.")
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Passphrase") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = passphrase.isNotBlank(),
                    onClick = {
                        val chars = passphrase.toCharArray()
                        if (isBackup) {
                            backupUri?.let { vm.backup(it, chars) }
                            backupUri = null
                        } else {
                            restoreUri?.let { vm.restore(it, chars) }
                            restoreUri = null
                        }
                        passphrase = ""
                    }
                ) {
                    Text(if (isBackup) "Simpan" else "Pulihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupUri = null
                    restoreUri = null
                    passphrase = ""
                }) {
                    Text("Batal")
                }
            }
        )
    }
}
