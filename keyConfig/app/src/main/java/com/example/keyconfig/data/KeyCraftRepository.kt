package com.example.keyconfig.data

import com.example.keyconfig.data.local.TokenStore
import com.example.keyconfig.data.remote.AddToCartRequest
import com.example.keyconfig.data.remote.ApiResult
import com.example.keyconfig.data.remote.AuthData
import com.example.keyconfig.data.remote.CartDto
import com.example.keyconfig.data.remote.KeyCraftApi
import com.example.keyconfig.data.remote.LoginRequest
import com.example.keyconfig.data.remote.PartDto
import com.example.keyconfig.data.remote.PresetDto
import com.example.keyconfig.data.remote.PresetRequest
import com.example.keyconfig.data.remote.ReceiptDto
import com.example.keyconfig.data.remote.RegisterRequest
import com.example.keyconfig.data.remote.UpdateCartRequest
import com.example.keyconfig.data.remote.UserDto
import com.example.keyconfig.data.remote.safeApiCall

class KeyCraftRepository(
    private val api: KeyCraftApi,
    private val tokenStore: TokenStore
) {
    val session = tokenStore.session

    suspend fun register(name: String, email: String, password: String): ApiResult<AuthData> =
        safeApiCall { api.register(RegisterRequest(name.trim(), email.trim(), password)) }
            .alsoSaveSession()

    suspend fun login(email: String, password: String): ApiResult<AuthData> =
        safeApiCall { api.login(LoginRequest(email.trim(), password)) }
            .alsoSaveSession()

    suspend fun me(): ApiResult<UserDto> =
        when (val r = authed { safeApiCall { api.me() } }) {
            is ApiResult.Success -> ApiResult.Success(r.data.user, r.message)
            is ApiResult.Failure -> r
        }

    suspend fun getPresets(): ApiResult<List<PresetDto>> = authed { safeApiCall { api.getPresets() } }

    suspend fun getPreset(id: Int): ApiResult<PresetDto> = authed { safeApiCall { api.getPreset(id) } }

    suspend fun createPreset(body: PresetRequest): ApiResult<PresetDto> =
        authed { safeApiCall { api.createPreset(body) } }

    suspend fun updatePreset(id: Int, body: PresetRequest): ApiResult<PresetDto> =
        authed { safeApiCall { api.updatePreset(id, body) } }

    suspend fun deletePreset(id: Int): ApiResult<Int> =
        when (val r = authed { safeApiCall { api.deletePreset(id) } }) {
            is ApiResult.Success -> ApiResult.Success(r.data.id, r.message)
            is ApiResult.Failure -> r
        }

    suspend fun getParts(category: String? = null, search: String? = null): ApiResult<List<PartDto>> =
        safeApiCall { api.getParts(category, search?.trim()?.takeIf { it.isNotEmpty() }) }

    suspend fun getPart(id: Int): ApiResult<PartDto> = safeApiCall { api.getPart(id) }

    suspend fun getCart(): ApiResult<CartDto> = authed { safeApiCall { api.getCart() } }

    suspend fun addToCart(partId: Int, quantity: Int = 1): ApiResult<CartDto> =
        authed { safeApiCall { api.addToCart(AddToCartRequest(partId, quantity)) } }

    suspend fun updateCartItem(itemId: Int, quantity: Int): ApiResult<CartDto> =
        authed { safeApiCall { api.updateCartItem(itemId, UpdateCartRequest(quantity)) } }

    suspend fun removeCartItem(itemId: Int): ApiResult<CartDto> =
        authed { safeApiCall { api.removeCartItem(itemId) } }

    suspend fun checkout(): ApiResult<ReceiptDto> = authed { safeApiCall { api.checkout() } }

    suspend fun logout() = tokenStore.clear()

    private suspend fun ApiResult<AuthData>.alsoSaveSession(): ApiResult<AuthData> {
        if (this is ApiResult.Success) tokenStore.save(data.token, data.user.name, data.user.email)
        return this
    }

    private suspend fun <T> authed(block: suspend () -> ApiResult<T>): ApiResult<T> {
        val result = block()
        if (result is ApiResult.Failure && result.error.isUnauthorized) tokenStore.clear()
        return result
    }
}
