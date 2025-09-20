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
  - 直下にXXXRepositoryというクラスを作り、そこでデータのやり取りIFを実装します。
  - localとremote2つのパッケージを持ちます。
    - localはローカルDBであるRoomへのアクセスを行います
    - remoteはFirestoreへのアクセスを行います
- model
  - データのやり取りで必要なモデルクラスを定義します。DBのエンティティやFirestoreのコレクション・ドキュメントは絶対にこのパッケージに入れてはいけません。このmodelパッケージはアプリ全体を通してやりとりするピュアクラスです。FirestoreやDBの構成に依存するモデルクラス（Entityクラス）はそれぞれ`repository/local/entities/`や`repository/remote/entities`で定義しましょう

# レイヤー間のデータのやり取りにはResultパターンを利用しましょう
repositoryからUseCaseにデータを返す場合、try-catchでエラーハンドリングすると忘れる可能性があります。そこで、Sealed Classを使ったResultパターンを採用し、確実にエラーをViewModel側でハンドリングするよう配慮をお願いします。
