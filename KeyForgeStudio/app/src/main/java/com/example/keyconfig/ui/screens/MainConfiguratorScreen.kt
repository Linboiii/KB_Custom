package com.example.keyconfig.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.keyconfig.model.*
import com.example.keyconfig.ui.components.KeyboardCanvas
import com.example.keyconfig.viewmodel.ConfiguratorViewModel

private val SlateBg = Color(0xFF0B0E14)
private val PanelBg = Color(0xFF141822)
private val CardBg = Color(0xFF1C2230)
private val BorderCol = Color(0xFF2B3448)
private val NeonAccent = Color(0xFF00F0FF)

private val ColorSwatches = listOf(
    Color(0xFF1E2235),
    Color(0xFF00F0FF),
    Color(0xFFFF2A85),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFF8B5CF6),
    Color(0xFFE8ECE6),
    Color(0xFF3E5C4B),
    Color(0xFF18191C),
    Color(0xFFEF4444)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainConfiguratorScreen(
    viewModel: ConfiguratorViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var layoutMenuExpanded by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val remappingKey = state.remappingKey
    if (remappingKey != null) {
        RemapKeyDialog(
            keyModel = remappingKey,
            onDismiss = { viewModel.dismissRemapDialog() },
            onConfirm = { p, s -> viewModel.saveKeyRemap(remappingKey.id, p, s) }
        )
    }

    Scaffold(
        containerColor = SlateBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PanelBg),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, tint = NeonAccent)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("KeyForge Studio", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("MVP Prototype • v0.1", color = Color.Gray, fontSize = 10.sp)
                        }
                    }
                },
                actions = {
                    Box {
                        OutlinedButton(
                            onClick = { layoutMenuExpanded = true },
                            border = BorderStroke(1.dp, NeonAccent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(state.layout.displayName, color = NeonAccent, fontSize = 12.sp)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = NeonAccent)
                        }

                        DropdownMenu(
                            expanded = layoutMenuExpanded,
                            onDismissRequest = { layoutMenuExpanded = false },
                            containerColor = CardBg
                        ) {
                            KeyboardLayoutType.entries.forEach { layoutOption ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = layoutOption.displayName,
                                            color = if (layoutOption.isImplemented) Color.White else Color.Gray,
                                            fontSize = 13.sp
                                        )
                                    },
                                    enabled = layoutOption.isImplemented,
                                    onClick = {
                                        viewModel.selectLayout(layoutOption)
                                        layoutMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = CardBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderCol),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.lastTypedPreview.isEmpty()) "Tap keys below to test..." else state.lastTypedPreview,
                            color = if (state.lastTypedPreview.isEmpty()) Color.Gray else NeonAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (state.lastTypedPreview.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Backspace,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { viewModel.clearPreview() }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                KeyboardCanvas(
                    state = state,
                    onKeyClick = { viewModel.onKeyPressed(it) }
                )

                Text(
                    text = "Swipe horizontally on keyboard for wider layouts",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }

            Surface(
                color = PanelBg,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                border = BorderStroke(1.dp, BorderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = NeonAccent
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Colorway", fontSize = 12.sp) },
                            icon = { Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("RGB Glow", fontSize = 12.sp) },
                            icon = { Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("Keymap", fontSize = 12.sp) },
                            icon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        when (selectedTab) {
                            0 -> ColorwayTabContent(state = state, viewModel = viewModel)
                            1 -> RgbTabContent(state = state, viewModel = viewModel)
                            2 -> KeymapTabContent(state = state, viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorwayTabContent(state: KeyboardUiState, viewModel: ConfiguratorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Aesthetic Presets", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(PresetRepository.presets) { preset ->
                val isSelected = state.selectedPresetName == preset.name
                Surface(
                    color = CardBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, if (isSelected) NeonAccent else BorderCol),
                    modifier = Modifier.clickable { viewModel.applyPreset(preset) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(preset.alphaColor)
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(preset.accentColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(preset.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        ColorRowSelector(
            title = "Alphas Color",
            selectedColor = state.alphaColor,
            onSelectColor = { viewModel.updateCategoryColor(KeyCategory.ALPHA, it) }
        )

        ColorRowSelector(
            title = "Modifiers Color",
            selectedColor = state.modifierColor,
            onSelectColor = { viewModel.updateCategoryColor(KeyCategory.MODIFIER, it) }
        )

        ColorRowSelector(
            title = "Accents Color",
            selectedColor = state.accentColor,
            onSelectColor = { viewModel.updateCategoryColor(KeyCategory.ACCENT, it) }
        )

        ColorRowSelector(
            title = "Case Frame Color",
            selectedColor = state.caseColor,
            onSelectColor = { viewModel.updateCaseColor(it) }
        )
    }
}

@Composable
private fun RgbTabContent(state: KeyboardUiState, viewModel: ConfiguratorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Lighting Effect Mode", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RgbMode.entries) { mode ->
                FilterChip(
                    selected = state.rgbMode == mode,
                    onClick = { viewModel.updateRgbMode(mode) },
                    label = { Text(mode.label, fontSize = 12.sp) }
                )
            }
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Underglow Brightness", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("${(state.rgbBrightness * 100).toInt()}%", color = NeonAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = state.rgbBrightness,
                onValueChange = { viewModel.updateRgbBrightness(it) },
                colors = SliderDefaults.colors(
                    thumbColor = NeonAccent,
                    activeTrackColor = NeonAccent
                )
            )
        }

        if (state.rgbMode == RgbMode.SOLID || state.rgbMode == RgbMode.BREATHING) {
            ColorRowSelector(
                title = "Static / Breathing LED Color",
                selectedColor = state.rgbColor,
                onSelectColor = { viewModel.updateRgbColor(it) }
            )
        }
    }
}

@Composable
private fun KeymapTabContent(state: KeyboardUiState, viewModel: ConfiguratorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            color = CardBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderCol),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Active Keymap Layer", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (state.isFnLayerActive) "Layer 1 (FN Secondary Legends)" else "Layer 0 (Base Primary Legends)",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = state.isFnLayerActive,
                    onCheckedChange = { viewModel.toggleFnLayer(it) }
                )
            }
        }

        Text("Key Interaction Mode", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InteractionMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.interactionMode == mode,
                    onClick = { viewModel.setInteractionMode(mode) },
                    label = { Text(mode.label, fontSize = 12.sp) }
                )
            }
        }

        Text(
            text = if (state.interactionMode == InteractionMode.REMAP) {
                "Remap Mode active: Tap any keycap on the keyboard above to edit its Base and FN legend."
            } else {
                "Test Mode active: Tap any keycap above to preview key depression and test typing output."
            },
            color = Color(0xFF94A3B8),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ColorRowSelector(
    title: String,
    selectedColor: Color,
    onSelectColor: (Color) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ColorSwatches) { swatch ->
                val isSelected = swatch == selectedColor
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) NeonAccent else BorderCol,
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(swatch) }
                )
            }
        }
    }
}

@Composable
private fun RemapKeyDialog(
    keyModel: KeyModel,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var primaryText by remember { mutableStateOf(keyModel.primaryLegend) }
    var secondaryText by remember { mutableStateOf(keyModel.secondaryLegend) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelBg,
        title = { Text("Remap Key (${keyModel.id.uppercase()})", color = Color.White, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = primaryText,
                    onValueChange = { primaryText = it.take(6) },
                    label = { Text("Layer 0 (Base Legend)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = secondaryText,
                    onValueChange = { secondaryText = it.take(6) },
                    label = { Text("Layer 1 (FN Legend)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(primaryText, secondaryText) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        }
    )
}
