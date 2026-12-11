package com.example.keyconfig.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.keyconfig.KeyboardViewModel
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.ui.auth.AuthViewModel
import com.example.keyconfig.ui.builds.SavedBuildsViewModel
import com.example.keyconfig.ui.shop.CatalogViewModel

enum class StudioTab(val route: String, val label: String, val glyph: String) {
    BOARD("board", "Board", "⌨"),
    SWITCH_LAB("switch_lab", "Switch Lab", "⏚"),
    STORE("store", "Parts Store", "◫"),
    BUILDS("builds", "My Builds", "▦")
}

class SessionOwner : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
}

class AppViewModel : ViewModel() {
    var showRegister by mutableStateOf(false); private set
    var session by mutableStateOf(SessionOwner()); private set

    fun showRegister(show: Boolean) { showRegister = show }

    fun onLoggedOut() {
        showRegister = false
        session.viewModelStore.clear()
        session = SessionOwner()
    }

    override fun onCleared() {
        session.viewModelStore.clear()
    }
}

object ViewModelFactories {
    fun auth(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { AuthViewModel(repo) } }

    fun builds(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { SavedBuildsViewModel(repo) } }

    fun catalog(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { CatalogViewModel(repo) } }

    fun keyboard(repo: KeyCraftRepository): ViewModelProvider.Factory =
        viewModelFactory { initializer { KeyboardViewModel(repo, null) } }
}
