package com.example.keyconfig.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.keyconfig.KeyboardViewModel
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.data.remote.PresetDto
import com.example.keyconfig.ui.auth.AuthViewModel
import com.example.keyconfig.ui.builds.SavedBuildsViewModel

/** Screens shown while logged in. */
sealed interface Screen {
    data object Builds : Screen
    /** preset = null for a new build. openId makes every visit get a fresh ViewModel. */
    data class Visualizer(val preset: PresetDto?, val openId: Long) : Screen
}

/** Holds the current screen so it survives rotation. Auth screens depend on the session instead. */
class AppViewModel : ViewModel() {
    var screen by mutableStateOf<Screen>(Screen.Builds); private set
    var showRegister by mutableStateOf(false); private set

    private var nextOpenId = 0L

    fun openVisualizer(preset: PresetDto?) { screen = Screen.Visualizer(preset, nextOpenId++) }
    fun backToBuilds() { screen = Screen.Builds }
    fun showRegister(show: Boolean) { showRegister = show }
    fun onLoggedOut() { screen = Screen.Builds; showRegister = false }
}

object ViewModelFactories {
    fun auth(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { AuthViewModel(repo) } }

    fun builds(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { SavedBuildsViewModel(repo) } }

    fun keyboard(repo: KeyCraftRepository, preset: PresetDto?): ViewModelProvider.Factory =
        viewModelFactory { initializer { KeyboardViewModel(repo, preset) } }
}
