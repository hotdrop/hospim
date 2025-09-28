package jp.hotdrop.hospim.repository

import com.google.firebase.auth.FirebaseUser
import dagger.Reusable
import javax.inject.Inject
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.repository.remote.AuthRemoteDataSource

@Reusable
class AuthRepository @Inject constructor(
    private val remoteDataSource: AuthRemoteDataSource
) : BaseRepository() {

    fun fetchCurrentUser(): FirebaseUser? = remoteDataSource.currentUser()

    suspend fun signInWithGoogle(): AppResult<FirebaseUser> = execResult {
        remoteDataSource.signInWithGoogle()
    }

    suspend fun signOut(): AppCompletable = execComplete {
        remoteDataSource.signOut()
        AppCompletable.Complete
    }
}
