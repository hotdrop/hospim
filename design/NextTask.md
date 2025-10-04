# 次のタスク
## タスク依頼
`DailyRecordRemoteDataSource.kt`の`fetchAll`関数は毎回Firestore から全データを取得していますが、これは効率が悪いので修正を依頼したいです。

## 背景
* コレクション名は `"days"`。
* ドキュメントには `updatedAt: Instant` フィールドが必ず存在する。
* 現状は毎回全件取得しているが、**最新日付以降のデータだけ取得したい**。
* 保存・取得済みの「最後に取得した日付 (Instant)」は DataStore に保持する。
* 可読性を最優先する。**新規ファイルや新しいクラスは不要**。修正は既存の `fetchAll()` 関数だけに留めること。

### 要件
1. `fetchAll()` のクエリを「最後に取得した日付以降の updatedAt を持つドキュメント」に変更する。
   ```kotlin
   firestore.collection("days")
       .orderBy(FirestoreDailyRecord.FIELD_UPDATED_AT)
       .startAfter(lastSyncedDate)
       .get()
   ```
2. 引数で `lastSyncedDate: Instant?` を受け取り、null の場合は全件取得。
3. 返却は従来どおり `List<DailyRecord>`。
4. 呼び出し側で `records.lastOrNull()?.updatedAt` を保存し、次回の引数に渡す。
5. ページングや複雑なカーソル管理 (`lastDocId` など) は絶対に実装しないこと。**updatedAt だけで十分**。
6. 可読性を最大限に尊重する。不必要なファイル、クラス、関数、意味不明なマイグレーション処理は絶対に作らないこと

