package com.example.keyconfig.data

import com.example.keyconfig.data.local.TokenStore
import com.example.keyconfig.data.remote.ApiResult
import com.example.keyconfig.data.remote.AuthData
import com.example.keyconfig.data.remote.KeyCraftApi
import com.example.keyconfig.data.remote.LoginRequest
import com.example.keyconfig.data.remote.PresetDto
import com.example.keyconfig.data.remote.PresetRequest
import com.example.keyconfig.data.remote.RegisterRequest
import com.example.keyconfig.data.remote.UserDto
import com.example.keyconfig.data.remote.safeApiCall

/**
 * Single entry point for the UI. Saves the session after login/register and
 * clears it automatically when the server answers 401 (expired or invalid token),
 * which sends the app back to the login screen.
 */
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

    suspend fun createPreset(body: PresetRequest): ApiResult<PresetDto> =
        authed { safeApiCall { api.createPreset(body) } }

    suspend fun updatePreset(id: Int, body: PresetRequest): ApiResult<PresetDto> =
        authed { safeApiCall { api.updatePreset(id, body) } }

    suspend fun deletePreset(id: Int): ApiResult<Int> =
        when (val r = authed { safeApiCall { api.deletePreset(id) } }) {
            is ApiResult.Success -> ApiResult.Success(r.data.id, r.message)
            is ApiResult.Failure -> r
        }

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
