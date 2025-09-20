# Repository Guidelines

## Overall Rules
- Please answer in Japanese.
- Please provide a detailed explanation in Japanese.
- Please provide all the implementation code without omissions.
- Please clearly explain the justification and reason for the change, and the intention of the implementation.
- Please adhere to the basic principles of software development, such as the DRY principle, YAGNI, and SOLID principle. However, it is okay to prioritize the conventions of Android, and Kotlin over the principles.

## Coding Style & Naming Conventions
- Kotlin: Official style (`kotlin.code.style=official`). Use 4‑space indentation.
- Packages: lowercase (`jp.hotdrop.hospim...`).
- Classes/Composables: UpperCamelCase (e.g., `HomeViewModel`, `RecordScreen`).
- Functions/variables: lowerCamelCase.
- Compose: Keep UI state hoisted; suffix screens with `Screen`; preview names end with `Preview`.
- Dependency Injection: Android uses Hilt with KSP; prefer constructor injection.

# Project Architecture and Best Practices
1. 最新の`Material Design 3`のガイドラインとコンポーネントを使用します
2. 非同期操作には`Kotlin Coroutine`と`Flow`を使用します
3. Composeで作成した画面は`NavHostController`を使って画面遷移します
4. ViewModelは`Dagger Hilt`を使用してDIします。
5. ViewModelと`UI State`を使用して単方向データフローに従います。

# Compose UI Guideline
1. `remember` と `derivedStateOf` を適切に使用する
2. 1つの関数に全てのコンポーネントを実装するのではなく、適切に意味のある単位で分けること。例えば概要ラベルと`TextField`はそれぞれ関数を分けて可読性を保つ
3. Compose 修飾子の順序を適切に使用する
4. Compose 可能な関数の命名規則に従う規約
5. 適切な`@Preview(showBackground = true)`を実装する
6. `MutableState` による適切な状態管理を使用する
7. 適切なエラー処理と読み込み状態を実装する
8. アクセシビリティガイドラインに従う
9.  適切なアニメーションパターンを実装する

# edge-to-egde対応
基本的に画面のcontents部分は以下のBoxで括り`fillMaxSize`を指定してedge-to-edge対応すること
```kt
Box(
    modifier = Modifier
        .fillMaxSize()
        .background(Color.White)
        .padding(paddingValues)
)
```

# Performance Guideline
1. 適切なキーを使用して再コンポジションを最小限に抑える
2. LazyColumn と LazyRow による適切な遅延読み込みを使用する
3. 効率的な画像読み込みを実装する
4. 不要な更新を防ぐために適切な状態管理を使用する
5. 適切なライフサイクル認識に従う
6. 適切なメモリ管理を実装する
7. 適切なバックグラウンド処理を使用する