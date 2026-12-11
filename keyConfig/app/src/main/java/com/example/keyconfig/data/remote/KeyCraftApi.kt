package com.example.keyconfig.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface KeyCraftApi {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiEnvelope<AuthData>>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiEnvelope<AuthData>>

    @GET("auth/me")
    suspend fun me(): Response<ApiEnvelope<MeData>>

    @GET("presets")
    suspend fun getPresets(): Response<ApiEnvelope<List<PresetDto>>>

    @GET("presets/{id}")
    suspend fun getPreset(@Path("id") id: Int): Response<ApiEnvelope<PresetDto>>

    @POST("presets")
    suspend fun createPreset(@Body body: PresetRequest): Response<ApiEnvelope<PresetDto>>

    @PUT("presets/{id}")
    suspend fun updatePreset(@Path("id") id: Int, @Body body: PresetRequest): Response<ApiEnvelope<PresetDto>>

    @DELETE("presets/{id}")
    suspend fun deletePreset(@Path("id") id: Int): Response<ApiEnvelope<DeletedData>>

    @GET("parts")
    suspend fun getParts(
        @Query("category") category: String? = null,
        @Query("search") search: String? = null
    ): Response<ApiEnvelope<List<PartDto>>>

    @GET("parts/{id}")
    suspend fun getPart(@Path("id") id: Int): Response<ApiEnvelope<PartDto>>

    @GET("cart")
    suspend fun getCart(): Response<ApiEnvelope<CartDto>>

    @POST("cart")
    suspend fun addToCart(@Body body: AddToCartRequest): Response<ApiEnvelope<CartDto>>

    @PATCH("cart/{itemId}")
    suspend fun updateCartItem(@Path("itemId") itemId: Int, @Body body: UpdateCartRequest): Response<ApiEnvelope<CartDto>>

    @DELETE("cart/{itemId}")
    suspend fun removeCartItem(@Path("itemId") itemId: Int): Response<ApiEnvelope<CartDto>>

    @POST("cart/checkout")
    suspend fun checkout(): Response<ApiEnvelope<ReceiptDto>>
}
