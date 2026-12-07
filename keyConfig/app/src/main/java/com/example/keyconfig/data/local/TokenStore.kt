package com.example.keyconfig.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "keycraft_session")

/** Logged-in user. null token = logged out. */
data class Session(val token: String?, val userName: String, val userEmail: String) {
    val isLoggedIn get() = !token.isNullOrBlank()
}

/** Saves the JWT and basic user info in Preferences DataStore. */
class TokenStore(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("token")
        val NAME = stringPreferencesKey("user_name")
        val EMAIL = stringPreferencesKey("user_email")
    }

    val session: Flow<Session> = context.sessionDataStore.data.map { prefs ->
        Session(
            token = prefs[Keys.TOKEN],
            userName = prefs[Keys.NAME].orEmpty(),
            userEmail = prefs[Keys.EMAIL].orEmpty()
        )
    }

    suspend fun currentToken(): String? = session.first().token

    suspend fun save(token: String, name: String, email: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.NAME] = name
            prefs[Keys.EMAIL] = email
        }
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }
}
