@file:OptIn(ExperimentalLayoutApi::class)
package app.project.habitura.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import app.project.habitura.ui.appViewModel
import app.project.habitura.ui.calendar.CalendarScreen
import app.project.habitura.ui.habits.*
import app.project.habitura.ui.home.*
import app.project.habitura.ui.settings.*
import app.project.habitura.ui.statistics.StatisticsScreen

@Composable
fun HabituraNav() {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf(
        Triple("home", "Home", Icons.Outlined.Home), Triple("habits", "Habits", Icons.Outlined.Checklist),
        Triple("calendar", "Calendar", Icons.Outlined.CalendarMonth), Triple("statistics", "Statistics", Icons.Outlined.BarChart))
    val home = appViewModel { HomeViewModel(it) }
    val habits = appViewModel { HabitsViewModel(it) }
    val add = { nav.navigate("form/0") }
    val open = { id: Long -> nav.navigate("detail/$id") }
    val back: () -> Unit = { nav.popBackStack() }

    Scaffold(bottomBar = {
        if (tabs.any { it.first == route }) Surface(
            Modifier.fillMaxWidth().navigationBarsPadding(),
            shape = RectangleShape,
            shadowElevation = 0.dp,
            color = MaterialTheme.colorScheme.background
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    modifier = Modifier.height(72.dp),
                    windowInsets = WindowInsets(0),
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEach { (r, label, icon) ->
                        NavigationBarItem(route == r, {
                            nav.navigate(r) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        }, { Icon(icon, null, modifier = Modifier.size(24.dp)) },
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.secondary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ))
                    }
                }
            }
        }
    }) { padding ->
        NavHost(nav, "home", Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable("home") { HomeScreen(home, add, open) { nav.navigate("settings") } }
            composable("habits") { HabitListScreen(habits, add, open) }
            composable("calendar") { CalendarScreen(home, open) }
            composable("statistics") { StatisticsScreen(home, open) }
            composable("settings") {
                SettingsScreen(
                    appViewModel { SettingsViewModel(it) },
                    home,
                    back,
                    onBackup = { nav.navigate("backup") },
                    onExport = { nav.navigate("export") }
                )
            }
            composable("backup") {
                BackupRestoreScreen(appViewModel { SettingsViewModel(it) }, back)
            }
            composable("export") {
                ExportCsvScreen(appViewModel { SettingsViewModel(it) }, home, back)
            }
            composable("detail/{id}") { e ->
                val id = e.arguments!!.getString("id")!!.toLong()
                HabitDetailScreen(
                    habits,
                    id,
                    back,
                    onEdit = { nav.navigate("form/$id") },
                    onCalendar = { nav.navigate("calendar") }
                )
            }
            composable("form/{id}") { e -> HabitFormScreen(habits, e.arguments!!.getString("id")!!.toLong(), back) }
        }
    }
}
