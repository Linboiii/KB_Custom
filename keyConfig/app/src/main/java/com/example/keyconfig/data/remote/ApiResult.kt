package com.example.keyconfig.data.remote

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

/** A readable failure. fieldErrors maps a field name ("email") to its Zod message. */
data class ApiError(
    val status: Int?,
    val message: String,
    val fieldErrors: Map<String, String> = emptyMap()
) {
    val isUnauthorized get() = status == 401

    /** One string for snackbars: the main message plus each field message on its own line. */
    fun readable(): String =
        if (fieldErrors.isEmpty()) message
        else fieldErrors.values.joinToString(separator = "\n")
}

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T, val message: String?) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

private val gson = Gson()

/** Runs a Retrofit call and turns every outcome (2xx, 4xx/5xx, no network) into an ApiResult. */
suspend fun <T> safeApiCall(call: suspend () -> Response<ApiEnvelope<T>>): ApiResult<T> {
    return try {
        val response = call()
        val body = response.body()
        if (response.isSuccessful && body?.data != null) {
            ApiResult.Success(body.data, body.message)
        } else if (response.isSuccessful) {
            ApiResult.Failure(ApiError(response.code(), body?.message ?: "Empty response from server"))
        } else {
            ApiResult.Failure(parseError(response))
        }
    } catch (e: SocketTimeoutException) {
        // "failed to connect" = never reached the server; otherwise it connected but answered too slowly
        if (e.message?.contains("connect", ignoreCase = true) == true) ApiResult.Failure(unreachable())
        else ApiResult.Failure(ApiError(null, "The server took too long to respond. Try again."))
    } catch (e: IOException) {
        ApiResult.Failure(unreachable())
    } catch (e: JsonSyntaxException) {
        ApiResult.Failure(ApiError(null, "The server sent a response the app couldn't read."))
    }
}

private fun unreachable() = ApiError(
    null,
    "Can't reach the server at ${ApiClient.BASE_URL}. Make sure the backend is running " +
        "and KeyCraft is allowed to access your local network (App info → Permissions)."
)

private fun parseError(response: Response<*>): ApiError {
    val raw = runCatching { response.errorBody()?.string() }.getOrNull()
    val parsed = raw?.let { runCatching { gson.fromJson(it, ErrorBody::class.java) }.getOrNull() }

    val fieldErrors = parsed?.errors.orEmpty()
        .filter { !it.message.isNullOrBlank() }
        .associate { (it.field ?: "general") to it.message!! }

    val fallback = when (response.code()) {
        400 -> "Some fields are invalid"
        401 -> "Please log in again"
        403 -> "You don't have access to this"
        404 -> "Not found"
        409 -> "Already exists"
        in 500..599 -> "Server error (${response.code()}). Try again later."
        else -> "Request failed (${response.code()})"
    }
    return ApiError(response.code(), parsed?.message?.takeIf { it.isNotBlank() } ?: fallback, fieldErrors)
}
