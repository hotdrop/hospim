# はじめに
`./ADR-001.md`を読み、このアプリの仕様を理解して以下のタスクを遂行してください。

# 目的
Jetpack Composeを使ってBottomNavigationMenuを実装し、4つのメニューを表示するとともにメニューをタップすると各Screenが表示されるところまで実装する。

# やること
`ui`パッケージの各ディレクトリはそれぞれの画面のScreen.ktやComponentsを入れてください。
各Screenは以下の通り表示してください。この文字列はダミーなので`res/values/strings.xml`に定義する必要はありません。ComposeのTextコンポーザブルに直接埋め込んでください。

- カレンダー画面: Screen中央に「ここにカレンダーが表示されます」と文字列を表示する
- グラフ画面: Screen中央に「ここにグラフが表示されます」と文字列を表示する
- マイルストーン画面: Screen中央に「ここにマイルストーンが表示されます」と文字列を表示する
- 設定画面: Screen中央に「ここに設定が表示されます」と文字列を表示する

`MainActivity.kt`はプロジェクト作成時のテンプレートです。中身は書き換えてください。
`MainViewModel.kt`にViewModelのサンプルを載せています。以下のようにしてください。

## ViewModelのルール
```kt
// ViewModelは必ずHiltViewModelでDIする
@HiltViewModel
class PointGetViewModel @Inject constructor(
    private val sampleUseCase: SampleUseCase  // UseCaseは必ずコンストラクタでDIする
) : BaseViewModel() {
    // uiStateを作る。絶対にここにprivate varなどでミュータブル変数や個別にStateFlowを作らない
    private val _uiState = MutableStateFlow(XXUiState())
    val uiState: StateFlow<XXUiState> = _uiState.asStateFlow()

    private fun sampleMethod() {
      // ロードが必要な処理は_uiStateを更新する
      _uiState.update { it.copy(isStartScreenLoading = true) }
      // usecaseのsuspend関数を実行する場合、BaseViewModelのdispatcherIOを経由して実行する
      when(val result = dispatcherIO { sampleUseCase.find() }) {
        is AppResult.Success -> _uiState.update {
          it.copy(...)  // _uiStateを更新する
        }
        is AppResult.Error -> _uiState.update {
          it.copy(...) // _uiStateを更新する
        }
      }
    }
}

// 画面のUiStateはかならずイミュータブルにする。
data class XXUiState(
    
)
```