package app.project.habitura.ui.settings

import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.project.habitura.notification.NotificationHelper
import app.project.habitura.ui.habits.TopRow
import app.project.habitura.ui.home.HomeViewModel

@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    homeViewModel: HomeViewModel,
    onBack: () -> Unit,
    onBackup: () -> Unit,
    onExport: () -> Unit,
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val data by homeViewModel.data.collectAsStateWithLifecycle()
    var permissionRevision by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        permissionRevision++
        onPauseOrDispose { }
    }
    val notificationsEnabled = remember(permissionRevision) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val exactAlarmEnabled = remember(permissionRevision) { NotificationHelper.canExact(context) }
    val batteryExempt = remember(permissionRevision) {
        NotificationHelper.isIgnoringBatteryOptimizations(context)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        TopRow("Pengaturan", onBack)

        SettingsGroup("PREFERENSI") {
            SettingsRow(
                Icons.Outlined.Notifications,
                "Pengingat",
                "Notifikasi habit",
                trailing = {
                    Switch(
                        settings.notifications,
                            vm::setNotifications,
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PermissionStatusRow(
                Icons.Outlined.NotificationsActive,
                "Notifikasi",
                if (notificationsEnabled) "Izin diberikan" else "Perlu diaktifkan",
                notificationsEnabled
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PermissionStatusRow(
                    Icons.Outlined.Alarm,
                    "Alarm tepat waktu",
                    if (exactAlarmEnabled) "Izin diberikan" else "Perlu diaktifkan",
                    exactAlarmEnabled
                )
            }
            if (!batteryExempt) {
                PermissionStatusRow(
                    Icons.Outlined.BatteryAlert,
                    "Pengoptimalan baterai",
                    "Bisa menunda pengingat",
                    false
                )
            }
            OutlinedButton(
                onClick = { context.openReminderPermissions(notificationsEnabled, exactAlarmEnabled, batteryExempt) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (notificationsEnabled && exactAlarmEnabled) "Kelola izin pengingat" else "Atur izin pengingat")
            }
        }

        SettingsGroup("TAMPILAN") {
            SettingsRow(
                Icons.Outlined.DarkMode,
                "Mode gelap",
                "Sesuaikan tampilan aplikasi",
                trailing = {
                    Switch(settings.darkTheme, vm::setDark, modifier = Modifier.heightIn(min = 48.dp))
                }
            )
        }

        SettingsGroup("DATA & PRIVASI") {
            SettingsRow(
                Icons.Outlined.Storage,
                "Penyimpanan lokal",
                "${data.habits.size} habit • ${data.logs.size} catatan",
                trailing = {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = "Data tersimpan di perangkat",
                            modifier = Modifier.padding(8.dp).size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsRow(
                Icons.Outlined.Backup,
                "Backup & restore",
                "Amankan atau pulihkan data",
                trailing = { Icon(Icons.Outlined.ChevronRight, null) },
                onClick = onBackup
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsRow(
                Icons.Outlined.TableView,
                "Ekspor CSV",
                "Simpan ringkasan sebagai file",
                trailing = { Icon(Icons.Outlined.ChevronRight, null) },
                onClick = onExport
            )
        }

        SettingsGroup("PENTING") {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer) {
                    Icon(
                        Icons.Outlined.Warning,
                        contentDescription = null,
                        modifier = Modifier.padding(9.dp).size(20.dp),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Penting: ") }
                        append("Jika Anda melakukan ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Force Stop") }
                        append(" pada Habitura (Settings → Apps → Habitura → Force Stop), backup otomatis, notifikasi peringatan dan alarm akan berhenti sampai Anda membuka kembali aplikasi.")
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.padding(9.dp).size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
private fun PermissionStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
) {
    SettingsRow(icon, title, subtitle, trailing = {
        Surface(
            shape = CircleShape,
            color = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.errorContainer
        ) {
            Text(
                if (enabled) "Aktif" else "Atur",
                Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onErrorContainer
            )
        }
    })
}

private fun Context.openReminderPermissions(
    notificationsEnabled: Boolean,
    exactAlarmEnabled: Boolean,
    batteryExempt: Boolean,
) {
    val intent = when {
        !notificationsEnabled && Build.VERSION.SDK_INT >= 26 ->
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        !notificationsEnabled ->
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        Build.VERSION.SDK_INT >= 31 && !exactAlarmEnabled ->
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))
        Build.VERSION.SDK_INT >= 23 && !batteryExempt ->
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
    }.apply {
        if (this@openReminderPermissions !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        startActivity(intent)
    } catch (error: ActivityNotFoundException) {
        Toast.makeText(this, "Pengaturan izin tidak tersedia di perangkat ini.", Toast.LENGTH_LONG).show()
    }
}
