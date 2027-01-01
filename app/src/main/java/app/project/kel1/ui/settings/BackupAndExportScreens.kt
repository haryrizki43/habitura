@file:OptIn(ExperimentalMaterial3Api::class)

package app.project.kel1.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.project.kel1.ui.components.Empty
import app.project.kel1.ui.components.pretty
import app.project.kel1.ui.habits.TopRow
import app.project.kel1.ui.home.HomeViewModel

@Composable
fun BackupRestoreScreen(vm: SettingsViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var restoreMode by remember { mutableStateOf(false) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var selectedTreeUri by remember { mutableStateOf<Uri?>(null) }
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var backupAction by remember { mutableStateOf<String?>(null) }

    val openTree = rememberLauncherForActivityResult(OpenDocumentTree()) { uri ->
        uri?.let {
            vm.rememberBackupFolder(it)
            if (backupAction == "FOLDER") {
                backupAction = null
            } else {
                selectedTreeUri = it
                passphrase = ""
                confirmPassphrase = ""
            }
        }
    }
    val openBackup = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        uri?.let {
            restoreUri = it
            passphrase = ""
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopRow("Backup & restore", onBack)
        Text(
            "Simpan salinan habit dan riwayatmu dengan aman. File backup terenkripsi dan hanya disimpan di folder pilihanmu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !restoreMode,
                onClick = { restoreMode = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) { Text("Backup") }
            SegmentedButton(
                selected = restoreMode,
                onClick = { restoreMode = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) { Text("Restore") }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Terenkripsi, tersimpan lokal", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Passphrase melindungi backup. Habitura tidak mengirimkannya ke server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!restoreMode) {
            BackupActions(
                folderName = if (settings.autoBackupUri.isBlank()) "Belum dipilih" else "Folder pilihanmu",
                autoBackup = settings.backupMode == "AUTO",
                onChooseFolder = {
                    backupAction = "FOLDER"
                    openTree.launch(null)
                },
                onAutoBackupChange = { enabled ->
                    if (enabled) {
                        backupAction = "AUTO"
                        openTree.launch(null)
                    } else {
                        vm.disableAutomaticBackup()
                    }
                },
                onManualBackup = {
                    val folder = settings.autoBackupUri
                    if (folder.isNotBlank()) {
                        selectedTreeUri = Uri.parse(folder)
                        backupAction = "MANUAL"
                    } else {
                        backupAction = "MANUAL"
                        openTree.launch(null)
                    }
                }
            )
        } else {
            RestoreActions(
                selectedFile = restoreUri?.lastPathSegment,
                onChooseFile = {
                    openBackup.launch(arrayOf("application/octet-stream", "application/json"))
                }
            )
        }

        if (message.isNotBlank()) {
            val isError = message.contains("gagal", ignoreCase = true) ||
                message.contains("tidak berhasil", ignoreCase = true) ||
                message.contains("tidak ditemukan", ignoreCase = true)
            Text(
                message,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Backup menggunakan file .hab dan berukuran maksimal 10 MB. Simpan passphrase dengan aman.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (restoreUri != null) {
        AlertDialog(
            onDismissRequest = {
                restoreUri = null
                passphrase = ""
            },
            shape = RoundedCornerShape(26.dp),
            title = { Text("Pulihkan data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Data saat ini akan diganti setelah file dan passphrase berhasil diverifikasi.")
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Passphrase backup") },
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
                        restoreUri?.let { vm.restore(it, chars) }
                        restoreUri = null
                        passphrase = ""
                    }
                ) { Text("Pulihkan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    restoreUri = null
                    passphrase = ""
                }) { Text("Batal") }
            }
        )
    }

    if (selectedTreeUri != null && backupAction != null) {
        val automatic = backupAction == "AUTO"
        AlertDialog(
            onDismissRequest = {
                selectedTreeUri = null
                backupAction = null
                passphrase = ""
                confirmPassphrase = ""
            },
            shape = RoundedCornerShape(26.dp),
            title = { Text(if (automatic) "Aktifkan backup otomatis" else "Backup sekarang") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (automatic) {
                            "Passphrase ini digunakan untuk backup otomatis berkala. Simpan dengan aman."
                        } else {
                            "Masukkan passphrase untuk mengenkripsi backup manual."
                        }
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Passphrase") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = PasswordVisualTransformation()
                    )
                    if (automatic) {
                        OutlinedTextField(
                            value = confirmPassphrase,
                            onValueChange = { confirmPassphrase = it },
                            label = { Text("Konfirmasi passphrase") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = passphrase.isNotBlank() &&
                        (!automatic || passphrase == confirmPassphrase),
                    onClick = {
                        val chars = passphrase.toCharArray()
                        selectedTreeUri?.let { uri ->
                            if (automatic) vm.enableAutomaticBackup(uri, chars)
                            else vm.backupNow(uri, chars)
                        }
                        selectedTreeUri = null
                        backupAction = null
                        passphrase = ""
                        confirmPassphrase = ""
                    }
                ) { Text(if (automatic) "Aktifkan" else "Backup") }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedTreeUri = null
                    backupAction = null
                    passphrase = ""
                    confirmPassphrase = ""
                }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun BackupActions(
    folderName: String,
    autoBackup: Boolean,
    onChooseFolder: () -> Unit,
    onAutoBackupChange: (Boolean) -> Unit,
    onManualBackup: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text("Folder backup", style = MaterialTheme.typography.titleSmall)
                    Text(folderName, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onChooseFolder) { Text("Ubah") }
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text("Backup otomatis", style = MaterialTheme.typography.titleSmall)
                    Text("Setiap 24 jam · retensi 30 hari", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    autoBackup,
                    onAutoBackupChange,
                    modifier = Modifier.semantics { contentDescription = "Backup otomatis" }
                )
            }
            Button(
                onClick = onManualBackup,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Backup sekarang")
            }
        }
    }
}

@Composable
private fun RestoreActions(selectedFile: String?, onChooseFile: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Outlined.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text("Pilih file backup", style = MaterialTheme.typography.titleSmall)
                    Text(
                        selectedFile ?: "File .hab dari folder perangkatmu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(
                onClick = onChooseFile,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (selectedFile == null) "Pilih file" else "Pilih file lain")
            }
            HorizontalDivider()
            Text(
                "Data saat ini akan diganti. Restore hanya berlangsung setelah file berhasil diverifikasi dan dibuka.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ExportCsvScreen(
    vm: SettingsViewModel,
    homeViewModel: HomeViewModel,
    onBack: () -> Unit,
) {
    val data by homeViewModel.data.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val createCsv = rememberLauncherForActivityResult(CreateDocument("text/csv")) { uri ->
        uri?.let(vm::exportCsv)
    }
    val sortedLogs = data.logs.sortedByDescending { it.date }
    val habits = data.habits.associateBy { it.id }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopRow("Ekspor riwayat", onBack)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Riwayatmu, siap dibawa.", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Simpan catatan penyelesaian sebagai CSV untuk dibuka di spreadsheet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.TableView, contentDescription = "File spreadsheet")
                }
            }
        }
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Catatan yang akan diekspor", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${sortedLogs.size} baris",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondary
                    ) {
                        Text(
                            "CSV · UTF-8",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
                HorizontalDivider()
                Text(
                    "Kolom: tanggal, habit, kategori, catatan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pratinjau catatan", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("Data tersimpan", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (sortedLogs.isEmpty()) {
                Empty("Belum ada catatan untuk diekspor.")
            } else {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        sortedLogs.take(4).forEachIndexed { index, log ->
                            val habit = habits[log.habitId]
                            Column(
                                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "${log.date.pretty("d MMM yyyy")} · ${habit?.title ?: "Habit dihapus"}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    listOfNotNull(
                                        habit?.category?.takeIf(String::isNotBlank),
                                        log.note?.takeIf(String::isNotBlank) ?: "Selesai"
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (index < minOf(sortedLogs.size, 4) - 1) HorizontalDivider()
                        }
                    }
                }
            }
        }
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.Shield, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tetap aman di perangkatmu", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Ekspor dibuat secara lokal. Nilai yang berpotensi dianggap formula oleh spreadsheet diberi prefiks pengaman.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (message.isNotBlank()) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.contains("gagal", ignoreCase = true)) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
        Button(
            onClick = { createCsv.launch("habitura-riwayat.csv") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Icon(Icons.Outlined.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Ekspor CSV")
        }
        Text(
            "${sortedLogs.size} catatan · Data aktual di perangkat",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
