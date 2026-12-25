package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import java.util.UUID
import com.google.firebase.Firebase
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import retrofit2.HttpException

data class DiscordSession(
    val discordId: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String,
    val accessToken: String
)

object DiscordAuthManager {
    const val DEFAULT_DISCORD_CLIENT_ID = "1323648757052608573"
    const val LOOPBACK_PORT = 48321
    const val LOOPBACK_REDIRECT_URI = "http://127.0.0.1:$LOOPBACK_PORT/oauth/discord"
    const val CUSTOM_SCHEME_REDIRECT_URI = "cameoholiday26://oauth/discord"
    const val DISCORD_REDIRECT_URI = CUSTOM_SCHEME_REDIRECT_URI
    const val FIREBASE_OIDC_REDIRECT_URI = "https://gen-lang-client-0468381270.firebaseapp.com/__/auth/handler"

    const val DISCORD_SCOPE = "identify email connections"

    private const val TAG = "DiscordAuth"
    private const val PREFS_NAME = "cameo_oauth_prefs"
    private const val KEY_DISCORD_CLIENT_ID = "discord_client_id"
    private const val KEY_DISCORD_REDIRECT_URI = "discord_redirect_uri_v3"
    private const val KEY_PENDING_STATE = "pending_oauth_state"
    private const val KEY_PENDING_CODE_VERIFIER = "pending_oauth_code_verifier"
    private const val KEY_PENDING_REDIRECT_URI = "pending_oauth_redirect_uri"
    private const val KEY_PENDING_CLIENT_ID = "pending_oauth_client_id"
    private const val KEY_PENDING_STATE_EXPIRES_AT = "pending_oauth_state_expires_at"
    private const val KEY_SAVED_DISCORD_ID = "discord_saved_id"
    private const val KEY_SAVED_DISCORD_DISPLAY_NAME = "discord_saved_display_name"
    private const val KEY_SAVED_DISCORD_USERNAME = "discord_saved_username"
    private const val KEY_SAVED_DISCORD_AVATAR_URL = "discord_saved_avatar_url"
    private const val KEY_APP_DEVICE_ID = "app_device_id"
    private const val STATE_TTL_MS = 10 * 60 * 1000L
    private const val LOOPBACK_LIFETIME_MS = 3 * 60 * 1000L
    private const val MAX_CALLBACK_BODY_BYTES = 4096

    private val secureRandom = SecureRandom()
    private val oauthScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var pendingOAuthState: String? = null
    @Volatile
    private var pendingCodeVerifier: String? = null
    @Volatile
    private var pendingRedirectUri: String? = null
    @Volatile
    private var pendingClientId: String? = null
    @Volatile
    private var pendingExpiresAt: Long = 0L
    @Volatile
    private var isExchangingCallback: Boolean = false
    @Volatile
    private var loopbackJob: Job? = null
    @Volatile
    private var activeServerSocket: ServerSocket? = null

    private val _discordSession = MutableStateFlow<DiscordSession?>(null)
    val discordSession: StateFlow<DiscordSession?> = _discordSession.asStateFlow()

    private val _pendingInviteRoomCode = MutableStateFlow<String?>(null)
    val pendingInviteRoomCode: StateFlow<String?> = _pendingInviteRoomCode.asStateFlow()

    private val _authStatusMessage = MutableStateFlow<String?>(null)
    val authStatusMessage: StateFlow<String?> = _authStatusMessage.asStateFlow()

    private val _isAuthorizing = MutableStateFlow(false)
    val isAuthorizing: StateFlow<Boolean> = _isAuthorizing.asStateFlow()

    private val apiService: DiscordApiService by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://discord.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(DiscordApiService::class.java)
    }

    fun getSavedClientId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DISCORD_CLIENT_ID, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_DISCORD_CLIENT_ID
    }

    fun saveClientId(context: Context, clientId: String) {
        val sanitized = clientId.trim().filter { it.isDigit() }
        val valueToSave = sanitized.ifBlank { DEFAULT_DISCORD_CLIENT_ID }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISCORD_CLIENT_ID, valueToSave)
            .apply()
    }

    fun getSavedRedirectUri(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DISCORD_REDIRECT_URI, null)
            ?.takeIf { it == CUSTOM_SCHEME_REDIRECT_URI || it == LOOPBACK_REDIRECT_URI }
            ?: CUSTOM_SCHEME_REDIRECT_URI
    }

    fun saveRedirectUri(context: Context, redirectUri: String) {
        val allowed = if (redirectUri == LOOPBACK_REDIRECT_URI) {
            LOOPBACK_REDIRECT_URI
        } else {
            CUSTOM_SCHEME_REDIRECT_URI
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISCORD_REDIRECT_URI, allowed)
            .apply()
    }

    fun buildAuthorizeUrlPreview(
        clientId: String = DEFAULT_DISCORD_CLIENT_ID,
        redirectUri: String = CUSTOM_SCHEME_REDIRECT_URI
    ): String {
        val cleanId = clientId.trim().filter { it.isDigit() }.ifBlank { DEFAULT_DISCORD_CLIENT_ID }
        return Uri.Builder()
            .scheme("https")
            .authority("discord.com")
            .appendPath("oauth2")
            .appendPath("authorize")
            .appendQueryParameter("client_id", cleanId)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("scope", DISCORD_SCOPE)
            .build()
            .toString()
    }

    fun buildAuthorizeUrlPreview(context: Context): String {
        return buildAuthorizeUrlPreview(
            clientId = getSavedClientId(context),
            redirectUri = getSavedRedirectUri(context)
        )
    }

    fun clearStatusMessage() {
        _authStatusMessage.value = null
    }

    fun clearPendingInviteRoomCode() {
        _pendingInviteRoomCode.value = null
    }

    /**
     * Generates and persists a privacy-safe random UUID representing this app installation.
     */
    fun getOrCreateDeviceId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_APP_DEVICE_ID, null)
            ?.takeIf { it.length >= 8 && it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
        if (existing != null) return existing
        val generated = "dev_${UUID.randomUUID().toString().replace("-", "")}"
        prefs.edit().putString(KEY_APP_DEVICE_ID, generated).apply()
        return generated
    }

    /**
     * Human-readable hardware model label (e.g., "Google Pixel 8").
     */
    fun getDeviceLabel(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val combined = when {
            model.startsWith(manufacturer, ignoreCase = true) -> model
            manufacturer.isNotBlank() && model.isNotBlank() -> "$manufacturer $model"
            model.isNotBlank() -> model
            manufacturer.isNotBlank() -> manufacturer
            else -> "Android Device"
        }
        return combined.replaceFirstChar { it.uppercase() }.take(60)
    }

    /**
     * Restores the non-secret Discord identity (ID, display name, username, avatar URL)
     * persisted locally so users stay connected across app restarts.
     * Note: OAuth access tokens are intentionally never persisted on disk.
     */
    fun restorePersistedSession(context: Context): DiscordSession? {
        val current = _discordSession.value
        if (current != null) return current
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val discordId = prefs.getString(KEY_SAVED_DISCORD_ID, null)?.takeIf { it.isNotBlank() }
            ?: return null
        val displayName = prefs.getString(KEY_SAVED_DISCORD_DISPLAY_NAME, null)?.takeIf { it.isNotBlank() }
            ?: "Discord Player"
        val username = prefs.getString(KEY_SAVED_DISCORD_USERNAME, null)?.takeIf { it.isNotBlank() }
            ?: displayName
        val avatarUrl = prefs.getString(KEY_SAVED_DISCORD_AVATAR_URL, null).orEmpty()
        val restored = DiscordSession(
            discordId = discordId,
            displayName = displayName.take(30),
            username = username.take(40),
            avatarUrl = avatarUrl,
            accessToken = ""
        )
        _discordSession.value = restored
        return restored
    }

    fun applyRestoredDiscordProfile(
        context: Context?,
        discordId: String,
        displayName: String,
        username: String,
        avatarUrl: String
    ) {
        if (discordId.isBlank()) return
        val existing = _discordSession.value
        val session = DiscordSession(
            discordId = discordId.take(64),
            displayName = displayName.ifBlank { existing?.displayName ?: "Discord Player" }.take(30),
            username = username.ifBlank { existing?.username ?: displayName }.take(40),
            avatarUrl = avatarUrl.ifBlank { existing?.avatarUrl.orEmpty() },
            accessToken = existing?.takeIf { it.discordId == discordId }?.accessToken.orEmpty()
        )
        _discordSession.value = session
        if (context != null) {
            savePersistedSession(context.applicationContext, session)
        }
    }

    private fun savePersistedSession(appContext: Context, session: DiscordSession) {
        // Persist non-secret identity metadata only (never persist raw OAuth access tokens)
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_DISCORD_ID, session.discordId.take(64))
            .putString(KEY_SAVED_DISCORD_DISPLAY_NAME, session.displayName.take(30))
            .putString(KEY_SAVED_DISCORD_USERNAME, session.username.take(40))
            .putString(KEY_SAVED_DISCORD_AVATAR_URL, session.avatarUrl.take(500))
            .apply()
    }

    private fun clearPersistedSession(context: Context?) {
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.remove(KEY_SAVED_DISCORD_ID)
            ?.remove(KEY_SAVED_DISCORD_DISPLAY_NAME)
            ?.remove(KEY_SAVED_DISCORD_USERNAME)
            ?.remove(KEY_SAVED_DISCORD_AVATAR_URL)
            ?.apply()
    }

    /**
     * Called from MainActivity.onResume so returning from the browser after cancelling
     * or hitting a Discord error page never leaves the Discord sign-in button stuck spinning.
     */
    fun onHostActivityResumed(incomingUri: Uri?) {
        val isOAuthReturn = incomingUri?.scheme == "cameoholiday26" && incomingUri.host == "oauth"
        if (!isOAuthReturn && !isExchangingCallback && _isAuthorizing.value) {
            _isAuthorizing.value = false
        }
    }

    /**
     * Launches Discord OAuth2 Authorization Code + PKCE flow via external browser.
     * Uses `cameoholiday26://oauth/discord` and `scope=identify email connections`.
     */
    fun launchDiscordOAuth(context: Context): Result<Unit> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Activity context required for Discord sign-in"))
        val appContext = context.applicationContext
        return try {
            val clientId = getSavedClientId(appContext)
            val redirectUri = getSavedRedirectUri(appContext)
            val nonceBytes = ByteArray(18)
            secureRandom.nextBytes(nonceBytes)
            val stateNonce = Base64.encodeToString(
                nonceBytes,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )

            val verifierBytes = ByteArray(32)
            secureRandom.nextBytes(verifierBytes)
            val codeVerifier = Base64.encodeToString(
                verifierBytes,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val challengeBytes = MessageDigest.getInstance("SHA-256")
                .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
            val codeChallenge = Base64.encodeToString(
                challengeBytes,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )

            savePendingAuthSession(
                appContext = appContext,
                state = stateNonce,
                codeVerifier = codeVerifier,
                redirectUri = redirectUri,
                clientId = clientId
            )
            _isAuthorizing.value = true

            if (redirectUri == LOOPBACK_REDIRECT_URI) {
                startLoopbackCallbackServer(appContext)
            } else {
                stopLoopbackCallbackServer()
            }

            val authUri = Uri.Builder()
                .scheme("https")
                .authority("discord.com")
                .appendPath("oauth2")
                .appendPath("authorize")
                .appendQueryParameter("client_id", clientId)
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("redirect_uri", redirectUri)
                .appendQueryParameter("scope", DISCORD_SCOPE)
                .appendQueryParameter("state", stateNonce)
                .appendQueryParameter("code_challenge", codeChallenge)
                .appendQueryParameter("code_challenge_method", "S256")
                .build()

            val intent = Intent(Intent.ACTION_VIEW, authUri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            activity.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            stopLoopbackCallbackServer()
            _isAuthorizing.value = false
            Log.e(TAG, "Failed to launch Discord OAuth", e)
            _authStatusMessage.value = "Could not open browser for Discord sign-in."
            Result.failure(e)
        }
    }

    /**
     * Optional Firebase Auth OIDC Sign-In for projects where `oidc.discord` is enabled in Firebase Console.
     */
    suspend fun signInWithFirebaseDiscordOidc(activity: Activity): Result<Unit> {
        return try {
            _isAuthorizing.value = true
            val provider = OAuthProvider.newBuilder("oidc.discord")
                .setScopes(listOf("identify", "email"))
                .build()
            val result = Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
            val user = result.user
            val oauthCred = result.credential as? com.google.firebase.auth.OAuthCredential
            val accessToken = oauthCred?.accessToken
            if (!accessToken.isNullOrBlank()) {
                fetchAndStoreDiscordUser(accessToken, activity.applicationContext)
            } else if (user != null) {
                val session = DiscordSession(
                    discordId = user.uid,
                    displayName = (user.displayName ?: "Discord Player").take(30),
                    username = (user.displayName ?: "Discord Player").take(40),
                    avatarUrl = user.photoUrl?.toString().orEmpty(),
                    accessToken = ""
                )
                savePersistedSession(activity.applicationContext, session)
                _discordSession.value = session
            }
            _isAuthorizing.value = false
            Result.success(Unit)
        } catch (e: CancellationException) {
            _isAuthorizing.value = false
            throw e
        } catch (e: Exception) {
            _isAuthorizing.value = false
            Log.w(TAG, "Firebase Discord OIDC unavailable or cancelled: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Handles `cameoholiday26://oauth/discord?...`, `cameocards://room?code=XYZ`,
     * and HTTPS WhatsApp invite links (`https://.../room?code=XYZ`).
     */
    suspend fun handleDeepLink(context: Context, uri: Uri?) {
        if (uri == null) return
        val appContext = context.applicationContext

        val inviteRoomCode = com.example.data.InviteLinkManager.extractRoomCodeFromUri(uri)
        if (!inviteRoomCode.isNullOrBlank()) {
            _pendingInviteRoomCode.value = inviteRoomCode
            return
        }

        if (uri.scheme == "cameoholiday26" && uri.host == "oauth") {
            val normalizedPath = uri.path?.trimEnd('/') ?: ""
            if (normalizedPath != "/discord") return

            // Loopback bridge already completed sign-in and only bounced back to foreground the app
            if (uri.getQueryParameter("completed") == "1") {
                _isAuthorizing.value = false
                return
            }

            val fragmentParams = parseKeyValueParams(uri.encodedFragment)
            val queryParams = parseKeyValueParams(uri.encodedQuery)
            val params = if (fragmentParams.isNotEmpty()) fragmentParams else queryParams
            processOAuthCallbackParams(appContext, params)
        }
    }

    suspend fun refreshDiscordProfile(context: Context? = null): Result<DiscordSession> {
        val current = _discordSession.value
            ?: return Result.failure(IllegalStateException("No active Discord session"))
        if (current.accessToken.isBlank()) return Result.success(current)
        return fetchAndStoreDiscordUser(current.accessToken, context?.applicationContext)
    }

    fun clearDiscordSession(context: Context? = null) {
        stopLoopbackCallbackServer()
        clearPendingState(context)
        clearPersistedSession(context)
        _discordSession.value = null
        _isAuthorizing.value = false
    }

    private suspend fun processOAuthCallbackParams(
        appContext: Context,
        params: Map<String, String>
    ): Boolean {
        isExchangingCallback = true
        _isAuthorizing.value = true
        try {
            return processOAuthCallbackParamsInternal(appContext, params)
        } finally {
            isExchangingCallback = false
        }
    }

    private suspend fun processOAuthCallbackParamsInternal(
        appContext: Context,
        params: Map<String, String>
    ): Boolean {
        val error = params["error"]
        if (!error.isNullOrBlank()) {
            val desc = params["error_description"]?.take(120)
            clearPendingState(appContext)
            stopLoopbackCallbackServer()
            _isAuthorizing.value = false
            _authStatusMessage.value = if (!desc.isNullOrBlank()) {
                "Discord sign-in failed: $desc"
            } else {
                "Discord sign-in cancelled or denied."
            }
            return false
        }

        val returnedState = params["state"]
        val pendingSession = consumePendingAuthSession(appContext)

        if (pendingSession == null || returnedState != pendingSession.state) {
            stopLoopbackCallbackServer()
            _isAuthorizing.value = false
            _authStatusMessage.value = "Discord sign-in verification failed. Please try again."
            Log.w(TAG, "OAuth state mismatch rejected")
            return false
        }

        val directToken = params["access_token"]
        val authCode = params["code"]

        val accessToken = when {
            !directToken.isNullOrBlank() -> directToken
            !authCode.isNullOrBlank() -> {
                try {
                    val tokenResponse = apiService.exchangeCodeForToken(
                        clientId = pendingSession.clientId,
                        code = authCode,
                        redirectUri = pendingSession.redirectUri,
                        codeVerifier = pendingSession.codeVerifier
                    )
                    tokenResponse.accessToken
                } catch (e: CancellationException) {
                    throw e
                } catch (e: HttpException) {
                    Log.e(TAG, "Discord token exchange HTTP ${e.code()}", e)
                    stopLoopbackCallbackServer()
                    _isAuthorizing.value = false
                    _authStatusMessage.value = if (e.code() == 400 || e.code() == 401) {
                        "Discord rejected code exchange (${e.code()}). Enable 'Public Client' under OAuth2 in Discord Developer Portal."
                    } else {
                        "Discord token exchange failed (HTTP ${e.code()})."
                    }
                    return false
                } catch (e: Exception) {
                    Log.e(TAG, "Discord token exchange error", e)
                    stopLoopbackCallbackServer()
                    _isAuthorizing.value = false
                    _authStatusMessage.value = "Failed to complete Discord sign-in."
                    return false
                }
            }
            else -> {
                stopLoopbackCallbackServer()
                _isAuthorizing.value = false
                _authStatusMessage.value = "No Discord authorization code or token received."
                return false
            }
        }

        val result = fetchAndStoreDiscordUser(accessToken, appContext)
        stopLoopbackCallbackServer()
        _isAuthorizing.value = false
        return result.isSuccess
    }

    private fun startLoopbackCallbackServer(appContext: Context) {
        stopLoopbackCallbackServer()
        loopbackJob = oauthScope.launch {
            val server = try {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), LOOPBACK_PORT), 8)
                    soTimeout = 1000
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to bind loopback OAuth callback server", e)
                return@launch
            }
            activeServerSocket = server
            val deadline = System.currentTimeMillis() + LOOPBACK_LIFETIME_MS

            try {
                while (isActive && !server.isClosed && System.currentTimeMillis() < deadline) {
                    val socket = try {
                        server.accept()
                    } catch (_: SocketTimeoutException) {
                        continue
                    } catch (_: Exception) {
                        break
                    }

                    socket.use { client ->
                        client.soTimeout = 5000
                        val input = BufferedInputStream(client.getInputStream())
                        val requestData = readHttpRequest(input) ?: return@use
                        val firstLine = requestData.headerText.lineSequence().firstOrNull().orEmpty()
                        val parts = firstLine.split(" ")
                        val method = parts.getOrNull(0).orEmpty()
                        val rawTarget = parts.getOrNull(1).orEmpty()
                        val pathOnly = rawTarget.substringBefore("?")

                        when {
                            method == "GET" && (pathOnly == "/oauth/discord" || pathOnly == "/oauth/discord/") -> {
                                // Check if Discord returned ?error=... in query parameters
                                val queryRaw = rawTarget.substringAfter("?", "")
                                if (queryRaw.contains("error=")) {
                                    val qParams = parseKeyValueParams(queryRaw)
                                    processOAuthCallbackParams(appContext, qParams)
                                }
                                writeHttpResponse(
                                    output = client.getOutputStream(),
                                    status = "200 OK",
                                    contentType = "text/html; charset=utf-8",
                                    body = LOOPBACK_BRIDGE_HTML
                                )
                            }
                            method == "POST" && pathOnly == "/oauth/discord/complete" -> {
                                val params = parseKeyValueParams(requestData.bodyText)
                                val ok = processOAuthCallbackParams(appContext, params)
                                writeHttpResponse(
                                    output = client.getOutputStream(),
                                    status = if (ok) "200 OK" else "400 Bad Request",
                                    contentType = "text/plain; charset=utf-8",
                                    body = if (ok) "OK" else "FAILED"
                                )
                                if (ok) {
                                    // Give browser a moment to receive 200 OK before shutting down
                                    return@launch
                                }
                            }
                            else -> {
                                writeHttpResponse(
                                    output = client.getOutputStream(),
                                    status = "404 Not Found",
                                    contentType = "text/plain; charset=utf-8",
                                    body = "Not found"
                                )
                            }
                        }
                    }
                }
            } finally {
                try {
                    server.close()
                } catch (_: Exception) {
                }
                if (activeServerSocket === server) {
                    activeServerSocket = null
                }
            }
        }
    }

    private fun stopLoopbackCallbackServer() {
        loopbackJob?.cancel()
        loopbackJob = null
        try {
            activeServerSocket?.close()
        } catch (_: Exception) {
        }
        activeServerSocket = null
    }

    private data class ParsedHttpRequest(
        val headerText: String,
        val bodyText: String
    )

    private fun readHttpRequest(input: BufferedInputStream): ParsedHttpRequest? {
        val headerBuf = ByteArrayOutputStream()
        var prev1 = 0
        var prev2 = 0
        var prev3 = 0
        var totalRead = 0
        while (totalRead < 8192) {
            val b = input.read()
            if (b == -1) break
            headerBuf.write(b)
            totalRead++
            if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                break
            }
            prev3 = prev2
            prev2 = prev1
            prev1 = b
        }
        if (totalRead == 0) return null
        val headerText = headerBuf.toString(Charsets.UTF_8.name())
        val contentLength = headerText.lineSequence()
            .firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            ?.toIntOrNull()
            ?.coerceIn(0, MAX_CALLBACK_BODY_BYTES)
            ?: 0

        val bodyBytes = ByteArray(contentLength)
        var offset = 0
        while (offset < contentLength) {
            val n = input.read(bodyBytes, offset, contentLength - offset)
            if (n <= 0) break
            offset += n
        }
        val bodyText = if (offset > 0) String(bodyBytes, 0, offset, Charsets.UTF_8) else ""
        return ParsedHttpRequest(headerText = headerText, bodyText = bodyText)
    }

    private fun writeHttpResponse(
        output: java.io.OutputStream,
        status: String,
        contentType: String,
        body: String
    ) {
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 ").append(status).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(bodyBytes.size).append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)
        output.write(headers)
        output.write(bodyBytes)
        output.flush()
    }

    private data class PendingAuthSession(
        val state: String,
        val codeVerifier: String,
        val redirectUri: String,
        val clientId: String
    )

    private fun savePendingAuthSession(
        appContext: Context,
        state: String,
        codeVerifier: String,
        redirectUri: String,
        clientId: String
    ) {
        val expiresAt = System.currentTimeMillis() + STATE_TTL_MS
        pendingOAuthState = state
        pendingCodeVerifier = codeVerifier
        pendingRedirectUri = redirectUri
        pendingClientId = clientId
        pendingExpiresAt = expiresAt
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_STATE, state)
            .putString(KEY_PENDING_CODE_VERIFIER, codeVerifier)
            .putString(KEY_PENDING_REDIRECT_URI, redirectUri)
            .putString(KEY_PENDING_CLIENT_ID, clientId)
            .putLong(KEY_PENDING_STATE_EXPIRES_AT, expiresAt)
            .apply()
    }

    private fun consumePendingAuthSession(appContext: Context): PendingAuthSession? {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val memState = pendingOAuthState
        val memVerifier = pendingCodeVerifier
        val memRedirect = pendingRedirectUri
        val memClientId = pendingClientId
        val memExpiresAt = pendingExpiresAt

        val storedState = prefs.getString(KEY_PENDING_STATE, null)
        val storedVerifier = prefs.getString(KEY_PENDING_CODE_VERIFIER, null)
        val storedRedirect = prefs.getString(KEY_PENDING_REDIRECT_URI, null)
        val storedClientId = prefs.getString(KEY_PENDING_CLIENT_ID, null)
        val storedExpiresAt = prefs.getLong(KEY_PENDING_STATE_EXPIRES_AT, 0L)
        val now = System.currentTimeMillis()

        clearPendingState(appContext)

        if (!memState.isNullOrBlank() && !memVerifier.isNullOrBlank() && now <= memExpiresAt) {
            return PendingAuthSession(
                state = memState,
                codeVerifier = memVerifier,
                redirectUri = memRedirect ?: CUSTOM_SCHEME_REDIRECT_URI,
                clientId = memClientId ?: DEFAULT_DISCORD_CLIENT_ID
            )
        }
        if (!storedState.isNullOrBlank() && !storedVerifier.isNullOrBlank() && now <= storedExpiresAt) {
            return PendingAuthSession(
                state = storedState,
                codeVerifier = storedVerifier,
                redirectUri = storedRedirect ?: CUSTOM_SCHEME_REDIRECT_URI,
                clientId = storedClientId ?: DEFAULT_DISCORD_CLIENT_ID
            )
        }
        return null
    }

    private fun clearPendingState(context: Context?) {
        pendingOAuthState = null
        pendingCodeVerifier = null
        pendingRedirectUri = null
        pendingClientId = null
        pendingExpiresAt = 0L
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.remove(KEY_PENDING_STATE)
            ?.remove(KEY_PENDING_CODE_VERIFIER)
            ?.remove(KEY_PENDING_REDIRECT_URI)
            ?.remove(KEY_PENDING_CLIENT_ID)
            ?.remove(KEY_PENDING_STATE_EXPIRES_AT)
            ?.apply()
    }

    private suspend fun fetchAndStoreDiscordUser(
        accessToken: String,
        appContext: Context? = null
    ): Result<DiscordSession> {
        return try {
            val user = apiService.getCurrentUser("Bearer $accessToken")
            val session = DiscordSession(
                discordId = user.id,
                displayName = user.displayName.take(30),
                username = user.username.take(40),
                avatarUrl = user.avatarUrl,
                accessToken = accessToken
            )
            if (appContext != null) {
                savePersistedSession(appContext, session)
            }
            _discordSession.value = session
            _authStatusMessage.value = "Signed in with Discord as ${session.displayName}!"
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch Discord profile", e)
            _authStatusMessage.value = "Discord token verified, but failed to fetch profile."
            Result.failure(e)
        }
    }

    private fun parseKeyValueParams(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.trimStart('#', '?').split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else Uri.decode(pair.substring(0, idx)) to Uri.decode(pair.substring(idx + 1))
            }
            .toMap()
    }

    // Static self-contained bridge page: extracts Discord fragment token and POSTs it to loopback server,
    // then brings the Cameo Android app back to the foreground. Contains zero interpolated untrusted data.
    private val LOOPBACK_BRIDGE_HTML = """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width,initial-scale=1" />
          <title>Cameo Discord Sign-In</title>
          <style>
            body { margin:0; font-family:system-ui,sans-serif; background:#0b1220; color:#f8fafc; display:flex; align-items:center; justify-content:center; min-height:100vh; padding:24px; }
            .card { max-width:380px; width:100%; background:#162238; border:1px solid #f59e0b66; border-radius:20px; padding:24px; text-align:center; }
            h1 { font-size:20px; margin:0 0 8px; }
            p { font-size:14px; color:#94a3b8; margin:0 0 18px; }
            a.btn { display:inline-block; background:#10b981; color:#0b1220; font-weight:800; text-decoration:none; padding:12px 20px; border-radius:12px; }
          </style>
        </head>
        <body>
          <div class="card">
            <h1 id="title">Finishing Discord Sign-In...</h1>
            <p id="msg">Returning you to Cameo Holiday Edition.</p>
            <a id="ret" class="btn" href="cameoholiday26://oauth/discord?completed=1">Return to Cameo App</a>
          </div>
          <script>
            (function() {
              var hash = window.location.hash ? window.location.hash.substring(1) : '';
              var query = window.location.search ? window.location.search.substring(1) : '';
              var payload = hash || query;
              var titleEl = document.getElementById('title');
              var msgEl = document.getElementById('msg');
              var btnEl = document.getElementById('ret');
              if (!payload) {
                titleEl.textContent = 'No Discord response found';
                msgEl.textContent = 'Close this tab and tap Continue with Discord again.';
                return;
              }
              fetch('/oauth/discord/complete', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: payload
              }).then(function(res) {
                if (res.ok) {
                  titleEl.textContent = 'Discord Connected!';
                  msgEl.textContent = 'You can return to Cameo now.';
                  btnEl.href = 'cameoholiday26://oauth/discord?completed=1';
                  window.location.href = 'cameoholiday26://oauth/discord?completed=1';
                } else {
                  titleEl.textContent = 'Sign-In Verification Failed';
                  msgEl.textContent = 'Return to Cameo and try Continue with Discord again.';
                }
              }).catch(function() {
                var fallback = 'cameoholiday26://oauth/discord#' + payload;
                btnEl.href = fallback;
                window.location.href = fallback;
              });
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}
