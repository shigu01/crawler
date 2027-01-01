# 初めて実行する方へ

| やりたいこと | 必要なもの |
| --- | --- |
| 同梱のゲーム図鑑を取得する／開始 URL を指定する | JDK 21 以上 |
| Maven プロジェクトとしてビルドする | JDK 21 以上、Maven |
| [逐次版と並列版を比較する](benchmark.md#再現方法) | JDK 21 以上、Python 3.10 以上 |

デモは JDK 標準のコンパイラと HTTP サーバーを使います。初回に jsoup が手元にない場合だけインターネット接続が必要です。

## Windows

1. ZIP をダウンロードした場合は、エクスプローラーで「すべて展開」を選択します。
2. `demo.cmd` と `pom.xml` が並ぶフォルダを開き、アドレスバーに `powershell` と入力して Enter を押します。
3. `.\demo.cmd` を実行します。既に JDK 21 以上が使える場合は、そのままデモが始まります。

### JDK が見つからない場合

以下の方法から**一つ**を選びます。JDK は Java の開発キットで、コンパイラの `javac` を含みます。

**方法 A　WinGet でインストール**

```powershell
winget install --id EclipseAdoptium.Temurin.25.JDK -e
```

**方法 B　画面の案内に沿ってインストール**

[Temurin のダウンロードページ](https://adoptium.net/temurin/releases/) で Windows、使用中の CPU に合うアーキテクチャ、JDK 25 または 21、MSI を選択します。[インストーラー](https://adoptium.net/installation/windows/) で PATH への追加を有効にします。

方法 A・B ではインストール後に PowerShell を開き直し、次の順に実行します。バージョン番号の先頭が両方とも 21 以上であることを確認します。

```powershell
java -version
javac -version
.\demo.cmd
```

**方法 C　インストールせずに ZIP 版を使う**

[Temurin のダウンロードページ](https://adoptium.net/temurin/releases/) で Windows 用 JDK の ZIP を選び、[展開](https://adoptium.net/installation/archives/) します。次の例の `C:\Java\jdk-25` を、展開したフォルダのうち `bin` フォルダが直接入っている場所に置き換えます。

```powershell
$env:JAVA_HOME = 'C:\Java\jdk-25'
.\demo.cmd
```

この設定は現在の PowerShell で有効です。システムの環境変数は変更しません。`demo.cmd` は `JAVA_HOME\bin` に `javac.exe` があればその JDK を優先し、それ以外では PATH から探します。

## macOS・Linux

`java -version` と `javac -version` を確認します。見つからない場合や 21 未満の場合は、[Temurin の公式手順](https://adoptium.net/installation/) に従って、使用中の OS に合う JDK 25 または 21 を導入します。ターミナルを開き直し、リポジトリのルートで次を実行します。

```sh
java tools/Run.java
```

## うまくいかないとき

| 症状 | 確認・対処 |
| --- | --- |
| `demo.cmd` が見つからない | PowerShell では先頭の `.\` を付けます。`Get-Location` と `Get-ChildItem` で現在地とファイルを確認してください。ZIP の中身を展開したか、デモを含むブランチを取得したかも確認します。 |
| `mvn` が認識されない | デモの場合は `mvn compile` を省いて [デモの手順](../README.md#実行方法) を実行します。Maven で開発する場合は下記を参照してください。 |
| `ClassNotFoundException: com.crawler.CrawlerApp` | ビルド失敗、作業場所の違い、クラスパスの誤りが考えられます。プロジェクトのルートからデモを実行してください。コンパイルが失敗したら、最初のエラーを確認します。 |
| `SimpleFileServer` が見つからない、または `release version 21 not supported` | JDK のバージョンを確認します。Windows では `$env:JAVA_HOME` が古い JDK を指していないか確認し、必要に応じて方法 C と同じ手順で利用する JDK を選びます。 |
| jsoup を取得できない | Maven Central への接続を確認します。ネットワークが制限されている場合は、下記の手動配置も可能です。 |
| `missing.html` に対する HTTP 404 | デモの確認用リンクです。最大階層が2以上の場合、1件の失敗は想定どおりです。 |

### jsoup を手動で用意する場合

起動用プログラムは次の順にファイルを探します。どちらにもなければ自動取得します。

1. リポジトリ内の `target/lib/jsoup-1.18.3.jar`
2. ホームフォルダ内の `.m2/repository/org/jsoup/jsoup/1.18.3/jsoup-1.18.3.jar`

自動取得が難しい場合は、[Maven Central の jsoup 1.18.3](https://repo.maven.apache.org/maven2/org/jsoup/jsoup/1.18.3/jsoup-1.18.3.jar) をダウンロードし、1 の場所に保存します。`target/lib` がなければ作成します。SHA-256 が一致しない場合は実行を中止します。エラーで示されたファイルの入手元とバージョンを確認してください。

### Maven で開発する場合のみ

[Apache Maven のインストール手順](https://maven.apache.org/install.html) に沿ってバイナリを展開し、Maven の `bin` フォルダを PATH に追加します。新しいターミナルで `mvn -v` に Maven と Java のバージョンが表示されることを確認してから `mvn compile` を実行します。ビルドに成功すると `target/classes/com/crawler/CrawlerApp.class` が作成されます。

IDE の場合は `pom.xml` を Maven プロジェクトとして開き、JDK 21 以上を選びます。開始クラスは `com.crawler.CrawlerApp`、引数は [テストサイトの説明](../sample-site/README.md) を参照してください。
