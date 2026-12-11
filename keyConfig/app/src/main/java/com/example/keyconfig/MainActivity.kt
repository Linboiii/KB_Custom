package com.example.keyconfig

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.data.local.Session
import com.example.keyconfig.ui.AppViewModel
import com.example.keyconfig.ui.Screen
import com.example.keyconfig.ui.ViewModelFactories
import com.example.keyconfig.ui.auth.AuthViewModel
import com.example.keyconfig.ui.auth.LoginScreen
import com.example.keyconfig.ui.auth.RegisterScreen
import com.example.keyconfig.ui.builds.SavedBuildsScreen
import com.example.keyconfig.ui.builds.SavedBuildsViewModel
import com.example.keyconfig.ui.shop.CatalogScreen
import com.example.keyconfig.ui.shop.CatalogViewModel
import com.example.keyconfig.ui.theme.KeyCraftTheme
import com.example.keyconfig.ui.visualizer.MainConfiguratorScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val repository = (application as KeyCraftApp).repository
        setContent { KeyCraftTheme { KeyCraftRoot(repository) } }
    }
}

@Composable
fun KeyCraftRoot(repository: KeyCraftRepository) {
    val app: AppViewModel = viewModel()
    RequestLocalNetworkAccess()
    val session: Session? by repository.session.collectAsState(initial = null)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val current = session
        when {
            current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            !current.isLoggedIn -> {
                LaunchedEffect(Unit) { app.onLoggedOut() }
                val auth: AuthViewModel = viewModel(factory = ViewModelFactories.auth(repository))
                if (app.showRegister) {
                    BackHandler { app.showRegister(false) }
                    RegisterScreen(auth, onGoToLogin = { app.showRegister(false) })
                } else {
                    LoginScreen(auth, onGoToRegister = { app.showRegister(true) })
                }
            }

            else -> {
                val builds: SavedBuildsViewModel = viewModel(factory = ViewModelFactories.builds(repository))
                when (val screen = app.screen) {
                    Screen.Builds -> SavedBuildsScreen(
                        vm = builds,
                        userName = current.userName,
                        onOpen = { app.openVisualizer(it) },
                        onCreate = { app.openVisualizer(null) },
                        onShop = { app.openShop() }
                    )

                    Screen.Shop -> {
                        val catalog: CatalogViewModel = viewModel(factory = ViewModelFactories.catalog(repository))
                        CatalogScreen(catalog, onBack = { app.backToBuilds() })
                    }

                    is Screen.Visualizer -> {
                        val keyboard: KeyboardViewModel = viewModel(
                            key = "visualizer-${screen.openId}",
                            factory = ViewModelFactories.keyboard(repository, screen.preset)
                        )
                        MainConfiguratorScreen(keyboard, onBack = { app.backToBuilds() })
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestLocalNetworkAccess() {
    if (Build.VERSION.SDK_INT < 37) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val granted = context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }
}
