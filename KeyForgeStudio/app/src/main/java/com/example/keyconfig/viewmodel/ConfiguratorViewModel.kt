package com.example.keyconfig.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.example.keyconfig.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ConfiguratorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(KeyboardUiState())
    val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

    fun selectLayout(layout: KeyboardLayoutType) {
        if (!layout.isImplemented) return
        _uiState.update {
            it.copy(
                layout = layout,
                rows = LayoutRepository.getLayout(layout),
                lastTypedPreview = ""
            )
        }
    }

    fun applyPreset(preset: KeyboardPreset) {
        _uiState.update {
            it.copy(
                selectedPresetName = preset.name,
                alphaColor = preset.alphaColor,
                alphaTextColor = preset.alphaTextColor,
                modifierColor = preset.modifierColor,
                modifierTextColor = preset.modifierTextColor,
                accentColor = preset.accentColor,
                accentTextColor = preset.accentTextColor,
                caseColor = preset.caseColor,
                rgbColor = preset.defaultRgbColor
            )
        }
    }

    fun updateCategoryColor(category: KeyCategory, color: Color) {
        _uiState.update { state ->
            when (category) {
                KeyCategory.ALPHA -> state.copy(alphaColor = color, selectedPresetName = "Custom")
                KeyCategory.MODIFIER -> state.copy(modifierColor = color, selectedPresetName = "Custom")
                KeyCategory.ACCENT -> state.copy(accentColor = color, selectedPresetName = "Custom")
            }
        }
    }

    fun updateCaseColor(color: Color) {
        _uiState.update { it.copy(caseColor = color, selectedPresetName = "Custom") }
    }

    fun updateRgbMode(mode: RgbMode) {
        _uiState.update { it.copy(rgbMode = mode) }
    }

    fun updateRgbColor(color: Color) {
        _uiState.update { it.copy(rgbColor = color) }
    }

    fun updateRgbBrightness(brightness: Float) {
        _uiState.update { it.copy(rgbBrightness = brightness.coerceIn(0f, 1f)) }
    }

    fun toggleFnLayer(active: Boolean) {
        _uiState.update { it.copy(isFnLayerActive = active) }
    }

    fun setInteractionMode(mode: InteractionMode) {
        _uiState.update { it.copy(interactionMode = mode, remappingKey = null) }
    }

    fun onKeyPressed(key: KeyModel) {
        val current = _uiState.value
        if (current.interactionMode == InteractionMode.REMAP) {
            _uiState.update { it.copy(remappingKey = key) }
        } else {
            val activeLegend = if (current.isFnLayerActive && key.secondaryLegend.isNotBlank()) {
                key.secondaryLegend
            } else {
                key.primaryLegend
            }
            val updatedPreview = when (activeLegend) {
                "SPACE" -> current.lastTypedPreview + " "
                "⌫" -> current.lastTypedPreview.dropLast(1)
                "SHIFT", "CTRL", "ALT", "WIN", "FN", "CAPS", "TAB", "ENTER", "MENU" -> current.lastTypedPreview
                else -> (current.lastTypedPreview + activeLegend).takeLast(28)
            }
            _uiState.update { it.copy(lastTypedPreview = updatedPreview) }
        }
    }

    fun saveKeyRemap(keyId: String, newPrimary: String, newSecondary: String) {
        _uiState.update { state ->
            val updatedRows = state.rows.map { row ->
                row.map { key ->
                    if (key.id == keyId) {
                        key.copy(
                            primaryLegend = newPrimary.ifBlank { key.primaryLegend },
                            secondaryLegend = newSecondary
                        )
                    } else {
                        key
                    }
                }
            }
            state.copy(rows = updatedRows, remappingKey = null)
        }
    }

    fun dismissRemapDialog() {
        _uiState.update { it.copy(remappingKey = null) }
    }

    fun clearPreview() {
        _uiState.update { it.copy(lastTypedPreview = "") }
    }
}
