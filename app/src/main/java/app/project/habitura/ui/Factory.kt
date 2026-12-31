package app.project.habitura.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.project.habitura.HabituraApplication

@Composable
inline fun <reified T : ViewModel> appViewModel(crossinline create: (HabituraApplication) -> T): T {
    val app = LocalContext.current.applicationContext as HabituraApplication
    return viewModel(factory = viewModelFactory { initializer { create(app) } })
}
