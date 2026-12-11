package com.example.keyconfig.ui.auth

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.data.remote.ApiResult
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: KeyCraftRepository) : ViewModel() {
    var name by mutableStateOf(""); private set
    var email by mutableStateOf(""); private set
    var password by mutableStateOf(""); private set
    var loading by mutableStateOf(false); private set

    var fieldErrors by mutableStateOf<Map<String, String>>(emptyMap()); private set

    var error by mutableStateOf<String?>(null); private set

    fun onName(v: String) { name = v; clear("name") }
    fun onEmail(v: String) { email = v; clear("email") }
    fun onPassword(v: String) { password = v; clear("password") }

    fun onSwitchScreen() { password = ""; fieldErrors = emptyMap(); error = null }

    fun login() {
        val errs = buildMap {
            if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) put("email", "Enter a valid email")
            if (password.isEmpty()) put("password", "Enter your password")
        }
        if (errs.isNotEmpty()) { fieldErrors = errs; return }
        submit { repository.login(email, password) }
    }

    fun register() {
        val errs = buildMap {
            if (name.trim().length < 2) put("name", "Name must be at least 2 characters")
            if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) put("email", "Enter a valid email")
            if (password.length < 6) put("password", "Password must be at least 6 characters")
        }
        if (errs.isNotEmpty()) { fieldErrors = errs; return }
        submit { repository.register(name, email, password) }
    }

    private fun submit(call: suspend () -> ApiResult<*>) {
        if (loading) return
        loading = true
        error = null
        fieldErrors = emptyMap()
        viewModelScope.launch {
            when (val r = call()) {
                is ApiResult.Success -> password = ""
                is ApiResult.Failure -> {
                    fieldErrors = r.error.fieldErrors
                    error = if (r.error.fieldErrors.isEmpty()) r.error.message else null
                }
            }
            loading = false
        }
    }

    private fun clear(field: String) {
        if (field in fieldErrors) fieldErrors = fieldErrors - field
        error = null
    }
}
