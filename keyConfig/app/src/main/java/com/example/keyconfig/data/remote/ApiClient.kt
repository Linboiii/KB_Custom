package com.example.keyconfig.data.remote

import com.example.keyconfig.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Adds "Authorization: Bearer <token>" to every request when a token is saved in DataStore.
 * Runs on OkHttp's background thread, so reading DataStore with runBlocking is safe here.
 */
class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { tokenStore.currentToken() }
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}

object ApiClient {
    /**
     * 10.0.2.2 is the Android emulator's address for your computer's localhost.
     * On a real phone, use your computer's LAN IP (e.g. http://192.168.1.20:3000/api/)
     * and add that IP to res/xml/network_security_config.xml.
     */
    const val BASE_URL = "http://10.0.2.2:3000/api/"

    fun create(tokenStore: TokenStore): KeyCraftApi {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStore))
            .addInterceptor(logging)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(KeyCraftApi::class.java)
    }
}
