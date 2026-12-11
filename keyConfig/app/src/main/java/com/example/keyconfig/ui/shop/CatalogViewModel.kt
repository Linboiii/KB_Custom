package com.example.keyconfig.ui.shop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.data.remote.ApiResult
import com.example.keyconfig.data.remote.CartDto
import com.example.keyconfig.data.remote.PartDto
import com.example.keyconfig.data.remote.ReceiptDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class CatalogViewModel(private val repository: KeyCraftRepository) : ViewModel() {
    var category by mutableStateOf<String?>(null); private set
    var search by mutableStateOf(""); private set
    var parts by mutableStateOf<List<PartDto>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var loadError by mutableStateOf<String?>(null); private set
    var hasLoaded by mutableStateOf(false); private set

    var cart by mutableStateOf(CartDto(emptyList(), 0, 0.0)); private set
    var addingPartId by mutableStateOf<Int?>(null); private set
    var busyItemId by mutableStateOf<Int?>(null); private set
    var checkingOut by mutableStateOf(false); private set
    var receipt by mutableStateOf<ReceiptDto?>(null); private set

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null

    init {
        loadParts()
        loadCart()
    }

    fun selectCategory(c: String?) {
        if (c == category) return
        category = c
        loadParts()
    }

    fun changeSearch(text: String) {
        search = text.take(60)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            loadParts()
        }
    }

    fun loadParts() {
        loadJob?.cancel()
        loading = true
        loadJob = viewModelScope.launch {
            when (val r = repository.getParts(category, search)) {
                is ApiResult.Success -> {
                    parts = r.data
                    loadError = null
                    hasLoaded = true
                }
                is ApiResult.Failure -> {
                    if (parts.isEmpty()) loadError = r.error.readable()
                    else _messages.send(r.error.readable())
                }
            }
            loading = false
        }
    }

    fun loadCart() {
        viewModelScope.launch {
            when (val r = repository.getCart()) {
                is ApiResult.Success -> cart = r.data
                is ApiResult.Failure -> _messages.send(r.error.readable())
            }
        }
    }

    fun addToCart(part: PartDto) {
        if (addingPartId != null) return
        addingPartId = part.id
        viewModelScope.launch {
            when (val r = repository.addToCart(part.id)) {
                is ApiResult.Success -> {
                    cart = r.data
                    _messages.send("Added ${part.name}")
                }
                is ApiResult.Failure -> _messages.send(r.error.readable())
            }
            addingPartId = null
        }
    }

    fun changeQuantity(itemId: Int, quantity: Int) {
        if (busyItemId != null) return
        busyItemId = itemId
        viewModelScope.launch {
            when (val r = repository.updateCartItem(itemId, quantity.coerceIn(0, 99))) {
                is ApiResult.Success -> cart = r.data
                is ApiResult.Failure -> _messages.send(r.error.readable())
            }
            busyItemId = null
        }
    }

    fun remove(itemId: Int) {
        if (busyItemId != null) return
        busyItemId = itemId
        viewModelScope.launch {
            when (val r = repository.removeCartItem(itemId)) {
                is ApiResult.Success -> {
                    cart = r.data
                    _messages.send(r.message ?: "Removed")
                }
                is ApiResult.Failure -> _messages.send(r.error.readable())
            }
            busyItemId = null
        }
    }

    fun checkout() {
        if (checkingOut || cart.items.isEmpty()) return
        checkingOut = true
        viewModelScope.launch {
            when (val r = repository.checkout()) {
                is ApiResult.Success -> {
                    receipt = r.data
                    cart = CartDto(emptyList(), 0, 0.0)
                    loadParts()
                }
                is ApiResult.Failure -> _messages.send(r.error.readable())
            }
            checkingOut = false
        }
    }

    fun dismissReceipt() { receipt = null }
}
