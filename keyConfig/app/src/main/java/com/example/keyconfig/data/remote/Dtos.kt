package com.example.keyconfig.data.remote

data class ApiEnvelope<T>(
    val success: Boolean,
    val message: String?,
    val data: T?
)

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
    val customKeycapsJson: String,
    val switchType: String,
    val switchHousing: String,
    val switchStem: String,
    val springWeight: Int,
    val isLubed: Boolean,
    val isFilmed: Boolean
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
    val switchType: String?,
    val switchHousing: String?,
    val switchStem: String?,
    val springWeight: Int?,
    val isLubed: Boolean?,
    val isFilmed: Boolean?,
    val createdAt: String?,
    val updatedAt: String?
)

data class DeletedData(val id: Int)

data class PartDto(
    val id: Int,
    val name: String,
    val brand: String,
    val category: String,
    val price: Double,
    val stock: Int,
    val badge: String?,
    val description: String,
    val specsJson: String?,
    val specs: Map<String, Any?>?,
    val accentHex: String
)

data class CartItemDto(
    val id: Int,
    val partId: Int,
    val quantity: Int,
    val lineTotal: Double,
    val part: PartDto
)

data class CartDto(
    val items: List<CartItemDto>,
    val itemsCount: Int,
    val totalPrice: Double
)

data class AddToCartRequest(val partId: Int, val quantity: Int = 1)

data class UpdateCartRequest(val quantity: Int)

data class ReceiptItemDto(val name: String, val quantity: Int, val lineTotal: Double)

data class ReceiptDto(
    val orderId: String,
    val itemsCount: Int,
    val totalPaid: Double,
    val timestamp: String,
    val items: List<ReceiptItemDto>?
)
