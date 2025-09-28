# 次のタスク
Firebase Authenticationで`Google認証`を有効にし、アプリの登録とSHAの登録、jsonの追加、ライブラリの導入など必要な設定を行いました。
`SettingViewModel.kt`の以下の関数を実装してください。
- `onLoadUserInfo`関数
- `onLoginClick`関数
- `onLogoutClick`関数

- なお、以下に公式ドキュメントの記載内容を載せます。この内容を参考に実装してください。
実装に当たって、必ずFirebaseの処理は責務を分離しましょう。ViewModelでFirebaseのインスタンスを使ってFirebaseの処理を直接書くのはやめましょう。`AGENTS.md`に書かれた内容をよく読み、プロフェッショナルな開発者として可読性・可用性・性能を意識したコードを実装しましょう！

## Firebase公式ドキュメント: Android で Google を使用して認証する
Google でログインをアプリに統合します。手順の概要は次のとおりです。

### 手順1
GetGoogleIdOption を使用して Google ログイン リクエストをインスタンス化します。次に、GetCredentialRequest を使用して認証情報マネージャー リクエストを作成します。
```kotlin
// Instantiate a Google sign-in request
val googleIdOption = GetGoogleIdOption.Builder()
    // Your server's client ID, not your Android client ID.
    .setServerClientId(getString(R.string.default_web_client_id))
    // Only show accounts previously used to sign in.
    .setFilterByAuthorizedAccounts(true)
    .build()

// Create the Credential Manager request
val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()
```

上記のリクエストでは、「サーバー」のクライアント ID を setServerClientId メソッドに渡す必要があります。OAuth 2.0 クライアント ID を 確認するには:
- Google Cloud　コンソールの [認証情報] ページを開きます。
- ウェブ アプリケーション タイプのクライアント ID がバックエンド サーバーの OAuth 2.0 クライアント ID です。

「Google でログイン」を統合した後、ログイン アクティビティに次のようなコードが追加されていることを確認します。
```kotlin
private fun handleSignIn(credential: Credential) {
    // Check if credential is of type Google ID
    if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        // Create Google ID Token
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)

        // Sign in to Firebase with using the token
        firebaseAuthWithGoogle(googleIdTokenCredential.idToken)
    } else {
        Log.w(TAG, "Credential is not of type Google ID!")
    }
}
```

### 手順2
ログイン アクティビティの onCreate メソッドで、FirebaseAuth オブジェクトの共有インスタンスを取得します。

```kotlin
private lateinit var auth: FirebaseAuth
// ...
// Initialize Firebase Auth
auth = Firebase.auth
```

### 手順3
アクティビティを初期化するときに、ユーザーが現在ログインしているかどうかを確認します。

```kotlin
override fun onStart() {
    super.onStart()
    // Check if user is signed in (non-null) and update UI accordingly.
    val currentUser = auth.currentUser
    updateUI(currentUser)
}
```

### 手順4
手順 1 で作成したユーザーの Google ID トークンを取得し、Firebase 認証情報と交換し、Firebase 認証情報を使用して Firebase に対して認証を行います。
```kotlin
private fun firebaseAuthWithGoogle(idToken: String) {
    val credential = GoogleAuthProvider.getCredential(idToken, null)
    auth.signInWithCredential(credential)
        .addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                // Sign in success, update UI with the signed-in user's information
                Log.d(TAG, "signInWithCredential:success")
                val user = auth.currentUser
                updateUI(user)
            } else {
                // If sign in fails, display a message to the user
                Log.w(TAG, "signInWithCredential:failure", task.exception)
                updateUI(null)
            }
        }
}
```

signInWithCredential の呼び出しが成功した場合は、getCurrentUser メソッドを使用してユーザーのアカウント データを取得できます。

### 次のステップ
ユーザーが初めてログインすると、新しいユーザー アカウントが作成され、ユーザーがログイン時に使用した認証情報（ユーザー名とパスワード、電話番号、または認証プロバイダ情報）にアカウントがリンクされます。この新しいアカウントは Firebase プロジェクトの一部として保存され、ユーザーのログイン方法にかかわらず、プロジェクトのすべてのアプリでユーザーを識別するために使用できます。

### ログアウト
ユーザーのログアウトを行うには、signOut を呼び出します。 また、認証情報マネージャーのドキュメントで推奨されているように、すべての認証情報プロバイダから現在のユーザー認証情報の状態をクリアする必要があります。

```kotlin
private fun signOut() {
    // Firebase sign out
    auth.signOut()

    // When a user signs out, clear the current user credential state from all credential providers.
    lifecycleScope.launch {
        try {
            val clearRequest = ClearCredentialStateRequest()
            credentialManager.clearCredentialState(clearRequest)
            updateUI(null)
        } catch (e: ClearCredentialException) {
            Log.e(TAG, "Couldn't clear user credentials: ${e.localizedMessage}")
        }
    }
}
```
