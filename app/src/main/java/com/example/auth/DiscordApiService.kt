package com.example.auth

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class DiscordUserResponse(
    @Json(name = "id") val id: String,
    @Json(name = "username") val username: String,
    @Json(name = "global_name") val globalName: String? = null,
    @Json(name = "avatar") val avatar: String? = null
) {
    val displayName: String
        get() = globalName?.takeIf { it.isNotBlank() } ?: username

    val avatarUrl: String
        get() {
            val hash = avatar
            return if (!hash.isNullOrBlank()) {
                val ext = if (hash.startsWith("a_")) "gif" else "png"
                "https://cdn.discordapp.com/avatars/$id/$hash.$ext?size=256"
            } else {
                val index = try {
                    ((id.toBigInteger() shr 22) % 6.toBigInteger()).toInt()
                } catch (_: Exception) {
                    0
                }
                "https://cdn.discordapp.com/embed/avatars/$index.png"
            }
        }
}

@JsonClass(generateAdapter = true)
data class DiscordTokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "scope") val scope: String? = null
)

interface DiscordApiService {
    @FormUrlEncoded
    @POST("api/v10/oauth2/token")
    suspend fun exchangeCodeForToken(
        @Field("client_id") clientId: String,
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("code_verifier") codeVerifier: String
    ): DiscordTokenResponse

    @GET("api/v10/users/@me")
    suspend fun getCurrentUser(
        @Header("Authorization") authorization: String
    ): DiscordUserResponse
}
