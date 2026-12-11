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
import com.example.keyconfig.ui.shop.CatalogViewModel

sealed interface Screen {
    data object Builds : Screen
    data class Visualizer(val preset: PresetDto?, val openId: Long) : Screen
    data object Shop : Screen
}

class AppViewModel : ViewModel() {
    var screen by mutableStateOf<Screen>(Screen.Builds); private set
    var showRegister by mutableStateOf(false); private set

    private var nextOpenId = 0L

    fun openVisualizer(preset: PresetDto?) { screen = Screen.Visualizer(preset, nextOpenId++) }
    fun backToBuilds() { screen = Screen.Builds }
    fun openShop() { screen = Screen.Shop }
    fun showRegister(show: Boolean) { showRegister = show }
    fun onLoggedOut() { screen = Screen.Builds; showRegister = false }
}

object ViewModelFactories {
    fun auth(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { AuthViewModel(repo) } }

    fun builds(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { SavedBuildsViewModel(repo) } }

    fun catalog(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { CatalogViewModel(repo) } }

    fun keyboard(repo: KeyCraftRepository, preset: PresetDto?): ViewModelProvider.Factory =
        viewModelFactory { initializer { KeyboardViewModel(repo, preset) } }
}
