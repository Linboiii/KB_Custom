package com.example.keyconfig.data.remote

/** Every backend response: { success, message, data } */
data class ApiEnvelope<T>(
    val success: Boolean,
    val message: String?,
    val data: T?
)

/** Error body: { success: false, message, errors?: [{ field, message }] } */
data class ErrorBody(
    val success: Boolean?,
    val message: String?,
    val errors: List<FieldErrorDto>?
)

data class FieldErrorDto(val field: String?, val message: String?)

data class UserDto(
    val id: Int,
    val name: String,
    val email: String,
    val createdAt: String?,
    val presetCount: Int?
)

data class AuthData(val user: UserDto, val token: String)

data class MeData(val user: UserDto)

data class RegisterRequest(val name: String, val email: String, val password: String)

data class LoginRequest(val email: String, val password: String)

data class PresetRequest(
    val name: String,
    val layoutType: String,
    val alphaColor: String,
    val modifierColor: String,
    val accentColor: String,
    val caseColor: String,
    val rgbMode: String,
    val rgbBrightness: Float,
    val customKeycapsJson: String
)

data class PresetDto(
    val id: Int,
    val userId: Int,
    val name: String,
    val layoutType: String,
    val alphaColor: String,
    val modifierColor: String,
    val accentColor: String,
    val caseColor: String,
    val rgbMode: String,
    val rgbBrightness: Float,
    val customKeycapsJson: String?,
    val createdAt: String?,
    val updatedAt: String?
)

data class DeletedData(val id: Int)
