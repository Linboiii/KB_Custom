package com.example.keyconfig.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.keyconfig.KeyboardViewModel
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.data.remote.PresetDto
import com.example.keyconfig.ui.builds.SavedBuildsScreen
import com.example.keyconfig.ui.builds.SavedBuildsViewModel
import com.example.keyconfig.ui.shop.CatalogScreen
import com.example.keyconfig.ui.shop.CatalogViewModel
import com.example.keyconfig.ui.theme.KC
import com.example.keyconfig.ui.visualizer.MainConfiguratorScreen
import com.example.keyconfig.ui.visualizer.SwitchStudioScreen

private sealed interface PendingLoad {
    data class Open(val preset: PresetDto) : PendingLoad
    data object New : PendingLoad
}

@Composable
fun MainScaffold(repository: KeyCraftRepository, userName: String) {
    val keyboard: KeyboardViewModel = viewModel(key = "board", factory = ViewModelFactories.keyboard(repository))
    val catalog: CatalogViewModel = viewModel(key = "store", factory = ViewModelFactories.catalog(repository))
    val builds: SavedBuildsViewModel = viewModel(key = "builds", factory = ViewModelFactories.builds(repository))

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: StudioTab.BUILDS.route
    var pending by remember { mutableStateOf<PendingLoad?>(null) }

    fun go(tab: StudioTab) = nav.goTo(tab)

    fun runLoad(p: PendingLoad) {
        when (p) {
            is PendingLoad.Open -> keyboard.load(p.preset)
            PendingLoad.New -> keyboard.load(null)
        }
        go(StudioTab.BOARD)
    }

    fun requestLoad(p: PendingLoad) {
        val sameBuild = p is PendingLoad.Open && p.preset.id == keyboard.presetId
        when {
            sameBuild && !keyboard.hasUnsavedChanges -> go(StudioTab.BOARD)
            keyboard.hasUnsavedChanges -> pending = p
            else -> runLoad(p)
        }
    }

    Scaffold(
        containerColor = KC.Obsidian,
        bottomBar = {
            StudioNavBar(
                current = currentRoute,
                cartCount = catalog.cart.itemsCount,
                unsaved = keyboard.hasUnsavedChanges,
                onSelect = ::go
            )
        }
    ) { pad ->
        NavHost(
            navController = nav,
            startDestination = StudioTab.BUILDS.route,
            modifier = Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() }
        ) {
            composable(StudioTab.BOARD.route) {
                MainConfiguratorScreen(
                    vm = keyboard,
                    onNewBuild = { requestLoad(PendingLoad.New) },
                    onOpenSwitchLab = { go(StudioTab.SWITCH_LAB) }
                )
            }
            composable(StudioTab.SWITCH_LAB.route) {
                SwitchStudioScreen(vm = keyboard, onEquip = { go(StudioTab.BOARD) })
            }
            composable(StudioTab.STORE.route) {
                CatalogScreen(
                    vm = catalog,
                    onTryOnBoard = { part ->
                        keyboard.tryPart(part)
                        go(StudioTab.BOARD)
                    }
                )
            }
            composable(StudioTab.BUILDS.route) {
                SavedBuildsScreen(
                    vm = builds,
                    userName = userName,
                    activeId = keyboard.presetId,
                    onOpen = { requestLoad(PendingLoad.Open(it)) },
                    onCreate = { requestLoad(PendingLoad.New) }
                )
            }
        }
    }

    pending?.let { p ->
        AlertDialog(
            onDismissRequest = { pending = null },
            containerColor = KC.PanelSolid,
            title = { Text("Discard unsaved changes?", color = KC.TextHi) },
            text = {
                Text(
                    "\"${keyboard.buildName}\" has changes that aren't saved to the cloud yet. " +
                        if (p is PendingLoad.Open) "Open \"${p.preset.name}\" anyway?" else "Start a new build anyway?",
                    color = KC.TextMid
                )
            },
            confirmButton = { TextButton(onClick = { pending = null; runLoad(p) }) { Text("Discard", color = KC.Danger) } },
            dismissButton = { TextButton(onClick = { pending = null; go(StudioTab.BOARD) }) { Text("Keep editing") } }
        )
    }
}

private fun NavHostController.goTo(tab: StudioTab) {
    if (currentDestination?.route == tab.route) return
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun StudioNavBar(current: String, cartCount: Int, unsaved: Boolean, onSelect: (StudioTab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(KC.Obsidian.copy(alpha = 0.6f), KC.Obsidian)))
            .navigationBarsPadding()
            .padding(start = 10.dp, end = 10.dp, bottom = 8.dp, top = 4.dp)
    ) {
        val shape = RoundedCornerShape(22.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(KC.Panel)
                .border(1.dp, KC.Hairline, shape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudioTab.entries.forEach { tab ->
                val badge = when (tab) {
                    StudioTab.STORE -> if (cartCount > 0) (if (cartCount > 99) "99+" else "$cartCount") else null
                    StudioTab.BOARD -> if (unsaved) "•" else null
                    else -> null
                }
                NavItem(tab, selected = current == tab.route, badge = badge, modifier = Modifier.weight(1f)) { onSelect(tab) }
            }
        }
    }
}

@Composable
private fun NavItem(tab: StudioTab, selected: Boolean, badge: String?, modifier: Modifier, onClick: () -> Unit) {
    val glow by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow), label = "nav")
    val tint by animateColorAsState(if (selected) KC.TextHi else KC.TextLo, label = "navTint")
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .clip(shape)
            .background(KC.PanelRaised.copy(alpha = 0.9f * glow))
            .border(1.dp, KC.Cyan.copy(alpha = 0.35f * glow), shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Text(tab.glyph, fontSize = 19.sp, color = tint, modifier = Modifier.scale(1f + 0.12f * glow))
                if (badge != null) {
                    val isDot = badge == "•"
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = if (isDot) 6.dp else 12.dp, y = (-4).dp)
                            .then(if (isDot) Modifier.size(8.dp) else Modifier.height(16.dp))
                            .clip(CircleShape)
                            .background(if (isDot) KC.Amber else KC.Magenta)
                            .padding(horizontal = if (isDot) 0.dp else 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isDot) Text(badge, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(tab.label.uppercase(), fontFamily = KC.Mono, fontSize = 9.sp, letterSpacing = 0.6.sp, color = tint, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier.width(18.dp).height(2.dp).clip(CircleShape)
                    .drawBehind { drawRect(KC.Cyan.copy(alpha = glow)) }
            )
        }
    }
}
