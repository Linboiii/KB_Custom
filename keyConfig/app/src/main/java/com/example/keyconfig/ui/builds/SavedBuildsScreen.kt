package com.example.keyconfig.ui.builds

import androidx.compose.material3.ExtendedFloatingActionButton
import com.example.keyconfig.SwitchSpec
import com.example.keyconfig.SwitchType
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.BuildDesign
import com.example.keyconfig.Layouts
import com.example.keyconfig.RenderStyle
import com.example.keyconfig.RgbMode
import com.example.keyconfig.data.remote.PresetDto
import com.example.keyconfig.ui.common.GhostButton
import com.example.keyconfig.ui.common.GlowButton
import com.example.keyconfig.ui.common.MonoBadge
import com.example.keyconfig.ui.theme.KC
import com.example.keyconfig.ui.visualizer.KeyboardThumbnail
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedBuildsScreen(
    vm: SavedBuildsViewModel,
    userName: String,
    activeId: Int?,
    onOpen: (PresetDto) -> Unit,
    onCreate: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    var toDelete by remember { mutableStateOf<PresetDto?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refresh() }
    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        containerColor = KC.Obsidian,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (vm.hasLoaded) {
                ExtendedFloatingActionButton(
                    onClick = onCreate,
                    containerColor = KC.Cyan,
                    contentColor = Color(0xFF001F29),
                    text = { Text("New Build", fontWeight = FontWeight.Bold) },
                    icon = { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Light) }
                )
            }
        }
    ) { pad ->
        PullToRefreshBox(
            isRefreshing = vm.loading && vm.hasLoaded,
            onRefresh = vm::refresh,
            modifier = Modifier.padding(pad).fillMaxSize()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Header(userName, count = vm.presets.size, onLogout = { confirmLogout = true })
                }
                when {
                    !vm.hasLoaded && vm.loadError == null -> item(span = { GridItemSpan(maxLineSpan) }) {
                        StateBlock {
                            CircularProgressIndicator(color = KC.Cyan, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                            Text("SYNCING BUILDS", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 2.sp, color = KC.TextMid)
                        }
                    }
                    vm.loadError != null -> item(span = { GridItemSpan(maxLineSpan) }) {
                        StateBlock {
                            MonoBadge("LINK ERROR", color = KC.Danger, accent = KC.Danger)
                            Text("Couldn't load your builds", style = MaterialTheme.typography.titleMedium, color = KC.TextHi)
                            Text(vm.loadError.orEmpty(), textAlign = TextAlign.Center, color = KC.TextMid, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(4.dp))
                            GlowButton("Retry", vm::refresh, loading = vm.loading, loadingText = "Retrying")
                        }
                    }
                    else -> {
                        item { NewBuildTile(onCreate, empty = vm.presets.isEmpty()) }
                        items(vm.presets, key = { it.id }) { preset ->
                            BuildCard(
                                preset = preset,
                                active = preset.id == activeId,
                                deleting = vm.deletingId == preset.id,
                                onOpen = { onOpen(preset) },
                                onDelete = { toDelete = preset }
                            )
                        }
                        if (vm.presets.isEmpty()) item {
                            Column(
                                Modifier.fillMaxWidth().heightIn(min = 190.dp).padding(8.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("No builds yet", style = MaterialTheme.typography.titleMedium, color = KC.TextHi)
                                Spacer(Modifier.height(4.dp))
                                Text("Start a new build, style it, and save it to the cloud. It shows up here.",
                                    style = MaterialTheme.typography.bodySmall, color = KC.TextMid)
                            }
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    toDelete?.let { preset ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = KC.PanelSolid,
            title = { Text("Delete \"${preset.name}\"?", color = KC.TextHi) },
            text = { Text("This removes the build from your account. It can't be undone.", color = KC.TextMid) },
            confirmButton = { TextButton(onClick = { vm.delete(preset); toDelete = null }) { Text("Delete", color = KC.Danger) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } }
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = KC.PanelSolid,
            title = { Text("Log out?", color = KC.TextHi) },
            text = { Text("Your builds stay saved in the cloud.", color = KC.TextMid) },
            confirmButton = { TextButton(onClick = { confirmLogout = false; vm.logout() }) { Text("Log out", color = KC.Danger) } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Header(userName: String, count: Int, onLogout: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("KEYCRAFT", fontFamily = KC.Mono, fontSize = 12.sp, letterSpacing = 5.sp, color = KC.Cyan)
            Spacer(Modifier.weight(1f))
            GhostButton("LOG OUT", onLogout)
        }
        Spacer(Modifier.height(6.dp))
        Text("My Builds", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = KC.TextHi)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (userName.isNotBlank()) MonoBadge(userName.uppercase(), color = KC.TextHi, accent = KC.Cyan)
            MonoBadge("$count SAVED")
        }
    }
}

@Composable
private fun StateBlock(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 64.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) { content() }
}

@Composable
private fun NewBuildTile(onCreate: () -> Unit, empty: Boolean) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 190.dp)
            .clip(shape)
            .background(KC.Cyan.copy(alpha = if (empty) 0.07f else 0.04f))
            .drawBehind {
                drawRoundRect(
                    KC.Cyan.copy(alpha = 0.55f),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(17.dp.toPx()),
                    style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
                )
            }
            .clickable(onClick = onCreate)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(KC.PanelRaised, KC.PanelSolid)))
                .border(1.dp, KC.Cyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) { Text("+", color = KC.Cyan, fontSize = 28.sp, fontWeight = FontWeight.Light) }
        Spacer(Modifier.height(12.dp))
        Text("New build", color = KC.TextHi, fontWeight = FontWeight.SemiBold)
        Text("BLANK CANVAS", fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 1.sp, color = KC.TextLo)
    }
}

@Composable
private fun BuildCard(preset: PresetDto, active: Boolean, deleting: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val design = remember(preset) { BuildDesign.fromPreset(preset) }
    val keys = remember(design.layoutName) { Layouts.get(design.layoutName) }
    val style = remember(design) {
        RenderStyle(design.colorway, design.keyColors, design.rgbMode, design.rgbColor, design.rgbBrightness, design.caseMaterial)
    }
    val shape = RoundedCornerShape(18.dp)
    val rgbOn = design.rgbMode != RgbMode.OFF
    val rgbDot = if (design.rgbMode == RgbMode.RAINBOW_WAVE) KC.Magenta else Color(design.rgbColor)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(KC.PanelRaised.copy(alpha = 0.9f), KC.Panel)))
            .border(1.dp, if (active) KC.Cyan.copy(alpha = 0.6f) else KC.Hairline, shape)
            .clickable(onClick = onOpen)
    ) {
        Box(
            Modifier.fillMaxWidth().height(112.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFF101725), Color(0xFF080B12))))
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            KeyboardThumbnail(keys, style, primaryOf = { k -> design.keymap["0:${k.id}"] ?: k.label }, modifier = Modifier.padding(top = 26.dp))
            Row(Modifier.align(Alignment.TopStart).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MonoBadge(preset.layoutType)
                if (active) MonoBadge("ON BOARD", color = KC.Cyan, accent = KC.Cyan)
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 2.dp).size(9.dp)
                    .drawBehind { if (rgbOn) drawCircle(rgbDot.copy(alpha = 0.4f), radius = size.minDimension * 1.2f) }
                    .clip(CircleShape)
                    .background(if (rgbOn) rgbDot else Color.White.copy(alpha = 0.15f))
            )
        }
        Row(Modifier.fillMaxWidth().height(5.dp)) {
            listOf(design.colorway.alphas, design.colorway.mods, design.colorway.accents, design.colorway.case).forEach {
                Box(Modifier.weight(1f).fillMaxSize().background(Color(it)))
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(preset.name, color = KC.TextHi, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                (if (rgbOn) design.rgbMode.label.uppercase() else "LEDS OFF") + " · " + design.caseMaterial.code,
                fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 0.6.sp, color = KC.TextLo, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                switchBadge(design.switch),
                fontFamily = KC.Mono, fontSize = 10.sp, color = switchLed(design.switch), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            formatDate(preset.updatedAt)?.let {
                Text(it, fontSize = 11.sp, color = KC.TextMid, maxLines = 1)
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardAction("OPEN IN STUDIO", KC.Cyan, Modifier.weight(1f), enabled = true, onClick = onOpen)
                Spacer(Modifier.width(8.dp))
                if (deleting) {
                    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = KC.Danger)
                    }
                } else {
                    CardAction("DEL", KC.Danger, Modifier, enabled = true, onClick = onDelete)
                }
            }
        }
    }
}

@Composable
private fun CardAction(text: String, color: Color, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .height(34.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.45f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 0.6.sp, color = color, fontWeight = FontWeight.Bold, maxLines = 1) }
}

private fun switchBadge(s: SwitchSpec): String = buildString {
    append("${s.type.api} ${s.springWeight}g")
    if (s.isLubed) append(" • Lubed")
    if (s.isFilmed) append(" • Filmed")
}

private fun switchLed(s: SwitchSpec): Color = when (s.type) {
    SwitchType.LINEAR -> Color(0xFFFF6B78)
    SwitchType.TACTILE -> Color(0xFFD69A62)
    SwitchType.CLICKY -> Color(0xFF6FA0FF)
}

private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

private fun formatDate(iso: String?): String? =
    iso?.let { runCatching { Instant.parse(it).atZone(ZoneId.systemDefault()).format(dateFormat) }.getOrNull() }
