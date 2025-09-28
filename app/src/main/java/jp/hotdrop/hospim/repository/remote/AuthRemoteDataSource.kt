package jp.hotdrop.hospim.repository.remote

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import dagger.Reusable
import dagger.hilt.android.qualifiers.ApplicationContext
import jp.hotdrop.hospim.R
import javax.inject.Inject
import kotlinx.coroutines.tasks.await

@Reusable
class AuthRemoteDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseAuth: FirebaseAuth,
    private val credentialManager: CredentialManager
) {

    fun currentUser(): FirebaseUser? = firebaseAuth.currentUser

    suspend fun signInWithGoogle(): FirebaseUser {
        val response = executeCredentialRequest()
        val credential = response.credential
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw IllegalStateException("サポートされていない認証情報タイプです: ${credential::class.simpleName}")
        }

        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
        return authResult.user ?: throw IllegalStateException("Firebaseユーザー情報の取得に失敗しました")
    }

    suspend fun signOut() {
        firebaseAuth.signOut()
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (error: ClearCredentialException) {
            throw IllegalStateException("認証情報のクリアに失敗しました", error)
        }
    }

    private suspend fun executeCredentialRequest(): GetCredentialResponse {
        val serverClientId = context.getString(R.string.default_web_client_id)

        return try {
            requestGoogleCredential(serverClientId, filterAuthorizedAccounts = true)
        } catch (error: GetCredentialException) {
            if (error is NoCredentialException) {
                try {
                    requestGoogleCredential(serverClientId, filterAuthorizedAccounts = false)
                } catch (fallbackError: GetCredentialException) {
                    throw IllegalStateException("Google認証の取得に失敗しました", fallbackError)
                }
            } else {
                throw IllegalStateException("Google認証の取得に失敗しました", error)
            }
        }
    }

    private suspend fun requestGoogleCredential(
        serverClientId: String,
        filterAuthorizedAccounts: Boolean
    ): GetCredentialResponse {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(serverClientId)
            .setFilterByAuthorizedAccounts(filterAuthorizedAccounts)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return credentialManager.getCredential(context, request)
    }
}
