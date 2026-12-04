package com.cal.app.data.remote

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.tasks.await

sealed interface AuthOutcome {
    data class Authorized(val accessToken: String) : AuthOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : AuthOutcome
    data class Error(val message: String) : AuthOutcome
}

class GoogleAuthManager(private val context: Context) {

    companion object {
        const val CALENDAR_SCOPE = "https://www.googleapis.com/auth/calendar"
    }

    suspend fun authorize(): AuthOutcome {
        return runCatching {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(CALENDAR_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(context)
                .authorize(request)
                .await()

            val pending = result.pendingIntent
            val token = result.accessToken
            when {
                result.hasResolution() && pending != null -> AuthOutcome.NeedsConsent(pending)
                !token.isNullOrBlank() -> AuthOutcome.Authorized(token)
                else -> AuthOutcome.Error("Google authorization returned no access token.")
            }
        }.getOrElse { error ->
            AuthOutcome.Error(
                error.localizedMessage
                    ?: "Google Play Services / OAuth client is unavailable on this device."
            )
        }
    }

    fun parseIntentResult(data: Intent?): AuthOutcome {
        if (data == null) return AuthOutcome.Error("Authorization was cancelled.")
        return runCatching {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                AuthOutcome.Authorized(token)
            } else {
                AuthOutcome.Error("No access token granted.")
            }
        }.getOrElse { error ->
            AuthOutcome.Error(error.localizedMessage ?: "Authorization failed.")
        }
    }
}
