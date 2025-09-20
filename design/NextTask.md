# はじめに
`./ADR-001.md`を読み、このアプリの仕様を理解して以下のタスクを遂行してください。

# 目的
まずはアプリのデータ層からビジネスロジックまで完成させたいです。

# 誓約事項
ローカルで少しずつ挙動を確認しながら進めたいので、Firebaseを使用する機能（Firestoreへのアクセス、Authenticationでの認証）は実装しないでください。メソッドだけ作成し中身は`// TODO`とコメントしてください。

# やること
以下のレイヤーで必要なクラスを実装してください。
- usecase
  - UIレイヤー(ViewModel)とデータレイヤー(Repository)間のデータの受け渡しをします。ビジネスロジックもここに記載します。ViewModelでCRUD処理が必要なった場合、絶対にRepositoryを直接操作してはいけません。必ずUseCaseレイヤーを経由します。
  - usecaseではコンストラクタ引数で必要なrepositoryクラスをDIします。
- repository
  - 直下にXXXRepositoryというクラスを作り、そこでデータのやり取りを実装します。
  - localとremote2つのパッケージを持ちます。
    - localはローカルDBであるRoomへのアクセスを行います
    - remoteはFirestoreへのアクセスを行います
- model
  - データのやり取りで必要なモデルクラスを定義します。DBのエンティティやFirestoreのコレクション・ドキュメントは絶対にこのパッケージに入れてはいけません。このmodelパッケージはアプリ全体を通してやりとりするピュアクラスです。FirestoreやDBの構成に依存するモデルクラス（Entityクラス）はそれぞれ`repository/local/entities/`や`repository/remote/entities`で定義しましょう
- レイヤー間のデータのやり取りにはResultパターンを利用しましょう
  - repositoryからUseCaseにデータを返す場合、try-catchでエラーハンドリングすると忘れる可能性があります。そこで、Sealed Classを使ったResultパターンを採用し、確実にエラーをViewModel側でハンドリングするよう配慮をお願いします。

# タスク分け
上記はUseCaseまでのレイヤーを一気に実装するとレビューと検証のサイクルが長くなり、仕様の擦り合せもしづらくなるので、以下のように段階に分けたいと思います。

## 1. モデルと Result 基盤整備
- [x] ステータス: 完了
model パッケージでアプリ全体の純粋モデル（DailyRecord, Medicine, Hospital, Visit など）を定義し、Result の sealed クラス（Success / Failure）を用意する。
ここでドメイン項目やフィールド命名、nullable/非nullable の扱いを固める

## 2. Repository 実装
- [x] ステータス: 完了
DailyRecordRepository, MedicineRepository, HospitalRepository の実装および操作（CRUD、同期キュー追加など）を定義。
DI 用に Hilt Module の骨組みだけ先に作り、後続の実装差し替えを容易にする。

## 3. Local（Room）実装
- [x] ステータス: 完了
DAO・Entity・TypeConverter を整備し、Repository のローカル実装（Room への CRUD）を実装。Roomに必要なDatabaseクラスのDIは`jp/hotdrop/hospim/di/`に実装してください。

## 4. Remote（Firestore）スタブ実装
- [x] ステータス: 完了
Firestore 各コレクションのエンティティクラスを定義し、Repository のリモート実装を作成。ただし `// TODO` の指示どおりメソッド本体は未実装にしておく。後で実装する際に備えて、引数・戻り値・例外の扱いだけ決める。

## 5. UseCase 実装
- [x] ステータス: 完了
ViewModel から利用するユースケース（例：GetDailyRecordUseCase, UpsertDailyRecordUseCase, GetActiveMedicinesUseCase 等）を作成し、Repository に委譲するビジネスロジックをまとめる。
ここでユースケース間の再利用性や DRY を意識して整理する。

## 6. 単体テスト／簡易検証
- [ ] ステータス: 次のタスクはここ
Room 実装を中心にユニットテストやローカルの挙動確認を行う。
Firestore は呼び出し部のみ確認し、TODO コメントが抜けていないかチェック。
