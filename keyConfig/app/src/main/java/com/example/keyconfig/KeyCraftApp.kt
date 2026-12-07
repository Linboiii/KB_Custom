package com.example.keyconfig

import android.app.Application
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.data.local.TokenStore
import com.example.keyconfig.data.remote.ApiClient

/** Builds the app's shared objects once (simple manual dependency injection). */
class KeyCraftApp : Application() {
    lateinit var repository: KeyCraftRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val tokenStore = TokenStore(this)
        repository = KeyCraftRepository(ApiClient.create(tokenStore), tokenStore)
    }
}
