package com.example.keyconfig.ui.builds

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.data.remote.ApiResult
import com.example.keyconfig.data.remote.PresetDto
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class SavedBuildsViewModel(private val repository: KeyCraftRepository) : ViewModel() {

    var presets by mutableStateOf<List<PresetDto>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    /** Full-screen error, only when there's nothing to show yet. */
    var loadError by mutableStateOf<String?>(null); private set
    var hasLoaded by mutableStateOf(false); private set
    var deletingId by mutableStateOf<Int?>(null); private set

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun refresh() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            when (val r = repository.getPresets()) {
                is ApiResult.Success -> {
                    presets = r.data
                    loadError = null
                    hasLoaded = true
                }
                is ApiResult.Failure -> {
                    if (presets.isEmpty()) loadError = r.error.readable()
                    else _messages.send(r.error.readable())
                }
            }
            loading = false
        }
    }

    fun delete(preset: PresetDto) {
        if (deletingId != null) return
        deletingId = preset.id
        viewModelScope.launch {
            when (val r = repository.deletePreset(preset.id)) {
                is ApiResult.Success -> {
                    presets = presets.filterNot { it.id == preset.id }
                    _messages.send("Deleted \"${preset.name}\"")
                }
                is ApiResult.Failure -> _messages.send(r.error.readable())
            }
            deletingId = null
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            presets = emptyList()
            hasLoaded = false
            loadError = null
        }
    }
}
