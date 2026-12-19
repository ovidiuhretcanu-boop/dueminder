package app.householdperiodic.sync

import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Drive access through Google Identity Services' AuthorizationClient.
 * Only the drive.appdata scope is requested: the app can see its own hidden folder and nothing
 * else in the user's Drive. The account is chosen by the user at runtime; nothing is hardcoded.
 */
class GoogleAuth(private val context: Context) {

    sealed interface Result {
        data class Token(val accessToken: String) : Result
        /** The user must pick an account or grant consent; launch this from an Activity. */
        data class NeedsUser(val intent: PendingIntent) : Result
    }

    private val request = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DRIVE_APPDATA)))
        .build()

    suspend fun authorize(): Result {
        val r = Identity.getAuthorizationClient(context).authorize(request).await()
        return r.toResult()
    }

    /** Background use: returns a token only if access was granted before. */
    suspend fun tokenSilently(): String? = (authorize() as? Result.Token)?.accessToken

    fun resultFromIntent(data: Intent?): Result? = runCatching {
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data).toResult()
    }.getOrNull()

    private fun AuthorizationResult.toResult(): Result {
        val pi = pendingIntent
        return if (hasResolution() && pi != null) Result.NeedsUser(pi)
        else Result.Token(requireNotNull(accessToken) { "No access token returned" })
    }

    companion object {
        const val DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
    }
}

suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
