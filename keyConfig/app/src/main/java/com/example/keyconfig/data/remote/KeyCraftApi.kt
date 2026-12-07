package com.example.keyconfig.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Retrofit service for the KeyCraft backend (paths are relative to ApiClient.BASE_URL). */
interface KeyCraftApi {

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiEnvelope<AuthData>>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiEnvelope<AuthData>>

    @GET("auth/me")
    suspend fun me(): Response<ApiEnvelope<MeData>>

    @GET("presets")
    suspend fun getPresets(): Response<ApiEnvelope<List<PresetDto>>>

    @POST("presets")
    suspend fun createPreset(@Body body: PresetRequest): Response<ApiEnvelope<PresetDto>>

    @PUT("presets/{id}")
    suspend fun updatePreset(@Path("id") id: Int, @Body body: PresetRequest): Response<ApiEnvelope<PresetDto>>

    @DELETE("presets/{id}")
    suspend fun deletePreset(@Path("id") id: Int): Response<ApiEnvelope<DeletedData>>
}
