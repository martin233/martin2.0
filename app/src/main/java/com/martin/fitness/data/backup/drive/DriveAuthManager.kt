package com.martin.fitness.data.backup.drive

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

sealed interface DriveAuthOutcome {
    data class Authorized(
        val accessToken: String,
        val accountEmail: String? = null
    ) : DriveAuthOutcome

    data class ResolutionRequired(
        val pendingIntent: PendingIntent?
    ) : DriveAuthOutcome

    data class Failed(
        val message: String,
        val isTransient: Boolean = false
    ) : DriveAuthOutcome
}

interface DriveTokenProvider {
    suspend fun authorizeSilently(accountEmail: String? = null): DriveAuthOutcome
    fun parseConsentResult(data: Intent?): DriveAuthOutcome
    suspend fun clearToken(accessToken: String)
    suspend fun revokeAccess(accountEmail: String?, lastAccessToken: String?)

    companion object {
        const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    }
}

/**
 * Google Play Services `Identity.getAuthorizationClient(...)` implementation requesting only
 * Drive's hidden `appDataFolder` scope (`drive.appdata`).
 *
 * Guardrail 1: When [accountEmail] is already stored (silent backups, lists, restores), pins the
 * `AuthorizationRequest` to `Account(email, "com.google")` so multi-account devices stay consistent;
 * omits `setAccount` on initial Connect or after Disconnect.
 */
class PlayServicesDriveAuthManager(
    private val context: Context
) : DriveTokenProvider {

    private val requestedScopes = listOf(Scope(DriveTokenProvider.DRIVE_APPDATA_SCOPE))

    override suspend fun authorizeSilently(accountEmail: String?): DriveAuthOutcome {
        return try {
            val builder = AuthorizationRequest.builder()
                .setRequestedScopes(requestedScopes)
            val pinnedEmail = accountEmail?.trim()?.takeIf { it.isNotEmpty() }
            if (pinnedEmail != null) {
                builder.setAccount(Account(pinnedEmail, GOOGLE_ACCOUNT_TYPE))
            }

            val result = Identity.getAuthorizationClient(context)
                .authorize(builder.build())
                .await()

            if (result.hasResolution()) {
                DriveAuthOutcome.ResolutionRequired(result.pendingIntent)
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    DriveAuthOutcome.Failed("Google Drive did not return an access token.")
                } else if (DriveTokenProvider.DRIVE_APPDATA_SCOPE !in result.grantedScopes) {
                    clearToken(token)
                    DriveAuthOutcome.ResolutionRequired(null)
                } else {
                    val resolvedEmail = result.toGoogleSignInAccount()?.email
                        ?: result.toGoogleSignInAccount()?.account?.name
                        ?: pinnedEmail
                    DriveAuthOutcome.Authorized(
                        accessToken = token,
                        accountEmail = resolvedEmail
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: ApiException) {
            when (e.statusCode) {
                CommonStatusCodes.SIGN_IN_REQUIRED,
                CommonStatusCodes.INVALID_ACCOUNT,
                CommonStatusCodes.RESOLUTION_REQUIRED ->
                    DriveAuthOutcome.ResolutionRequired(null)

                CommonStatusCodes.NETWORK_ERROR,
                CommonStatusCodes.TIMEOUT,
                CommonStatusCodes.INTERNAL_ERROR ->
                    DriveAuthOutcome.Failed(
                        message = mapPlayServicesError(e),
                        isTransient = true
                    )

                else ->
                    DriveAuthOutcome.Failed(
                        message = mapPlayServicesError(e),
                        isTransient = false
                    )
            }
        } catch (e: Throwable) {
            DriveAuthOutcome.Failed(e.message ?: "Google Drive authorization failed.")
        }
    }

    override fun parseConsentResult(data: Intent?): DriveAuthOutcome {
        if (data == null) {
            return DriveAuthOutcome.Failed("Google Drive consent was canceled.")
        }
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                DriveAuthOutcome.Failed("Authorization completed without an access token.")
            } else if (DriveTokenProvider.DRIVE_APPDATA_SCOPE !in result.grantedScopes) {
                DriveAuthOutcome.Failed(
                    "Google Drive permission was not granted. Please allow app-folder access and try again."
                )
            } else {
                val email = result.toGoogleSignInAccount()?.email
                    ?: result.toGoogleSignInAccount()?.account?.name
                DriveAuthOutcome.Authorized(
                    accessToken = token,
                    accountEmail = email
                )
            }
        } catch (e: ApiException) {
            DriveAuthOutcome.Failed(mapPlayServicesError(e))
        } catch (e: Throwable) {
            DriveAuthOutcome.Failed(e.message ?: "Unable to parse Google Drive consent result.")
        }
    }

    override suspend fun clearToken(accessToken: String) {
        if (accessToken.isBlank()) return
        try {
            val req = ClearTokenRequest.builder()
                .setToken(accessToken)
                .build()
            Identity.getAuthorizationClient(context)
                .clearToken(req)
                .await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Best-effort local token cache clear
        }
    }

    override suspend fun revokeAccess(accountEmail: String?, lastAccessToken: String?) {
        val cleanedEmail = accountEmail?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanedEmail != null) {
            try {
                val req = RevokeAccessRequest.builder()
                    .setAccount(Account(cleanedEmail, GOOGLE_ACCOUNT_TYPE))
                    .setScopes(requestedScopes)
                    .build()
                Identity.getAuthorizationClient(context)
                    .revokeAccess(req)
                    .await()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Fall through to local token cache clear so Disconnect always succeeds cleanly
            }
        }
        if (!lastAccessToken.isNullOrBlank()) {
            clearToken(lastAccessToken)
        }
    }

    private fun mapPlayServicesError(e: ApiException): String = when (e.statusCode) {
        CommonStatusCodes.NETWORK_ERROR, CommonStatusCodes.TIMEOUT ->
            "Network unavailable. Check your connection and try again."
        CommonStatusCodes.DEVELOPER_ERROR ->
            "OAuth setup mismatch (status 10). Register this app's SHA-1 for com.martin.fitness in Google Cloud Console."
        CommonStatusCodes.CANCELED ->
            "Google Drive sign-in was canceled."
        else -> "Google authorization failed (code ${e.statusCode})."
    }

    companion object {
        private const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }
}
