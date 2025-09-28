package jp.hotdrop.hospim.usecase

import com.google.firebase.auth.FirebaseUser
import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.repository.AuthRepository

@Reusable
class AuthUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    fun fetchCurrentUser(): FirebaseUser? = repository.fetchCurrentUser()

    suspend fun signInWithGoogle(): AppResult<FirebaseUser> {
        return repository.signInWithGoogle()
    }

    suspend fun signOut(): AppCompletable {
        return repository.signOut()
    }
}
