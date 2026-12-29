# オフライン閲覧用 Web クローラー

Java と jsoup で、指定した URL からリンクをたどり、HTML・画像・CSS・JavaScript を保存します。取得できたページ同士を相対パスで結び直し、配信元に接続できない環境でもページ間を移動できるようにしました。

[実行方法](#実行方法) · [実装の工夫](#実装の工夫) · [性能比較](#性能比較) · [テストサイト](sample-site/README.md)

## 保存結果

[テストサイト「BIT SHELF」](sample-site/) を最大階層3で取得し、配信サーバーを停止してから保存した `index.html` を開いた画面です。作品を選ぶと「作品紹介 → 遊び方 → 攻略のヒント」と進めます。

![保存したゲーム図鑑。3作品の画像と背景が表示され、右下に「ローカル保存版」とある](docs/images/offline.png)

**7ページと素材6件を保存**しました。存在しないページへのリンクを1件用意し、HTTP 404 が発生してもほかのページを保存できることを確認しました。複数のページで共有する画像や CSS も、同じ URL へのリクエストは1回です。

## 開発の背景

研究室でデータ収集の基礎を学ぶため、指定した階層まで Web サイトを取得し、オフラインでも元の表示とページ遷移をできるだけ再現する課題に取り組みました。特に難しかったのは、ブラウザーが HTML の外から読み込む画像の特定と、複数のページを同時に保存するときのリンク先の確定です。

| 段階 | 取り組んだ内容 |
| --- | --- |
| 研究室課題 | 再帰的なリンク巡回、並列取得、素材ごとの処理の共通化、CSS 内の画像取得、HTTP/HTTPS 以外のリンクの除外 |
| ポートフォリオ向けの改良 | 実行時の引数指定、重複取得の防止、取得失敗時の処理、保存先とリンクの整理、件数・時間の表示、テストサイトを使った検証 |

## 実行方法

JDK 25、Maven、Python 3.10 以上を用意します。HTML の取得と解析には [jsoup 1.18.3](pom.xml) を使います。Python はテストサイトの配信と性能比較に使います。以下はリポジトリのルートで実行してください。

### 1. テストサイトを起動する

```sh
python -m http.server 8000 --bind 127.0.0.1 --directory sample-site
```

ブラウザーで <http://127.0.0.1:8000/> を開きます。サーバーは起動したままにします。

### 2. 別のターミナルでビルドして実行する

Windows の PowerShell での実行例です。`JAVA_HOME` は JDK 25 のインストール先、Maven のローカルリポジトリは既定の場所を想定しています。

```powershell
mvn compile
$jsoup = "$HOME\.m2\repository\org\jsoup\jsoup\1.18.3\jsoup-1.18.3.jar"
& "$env:JAVA_HOME\bin\java.exe" -cp "target\classes;$jsoup" com.crawler.CrawlerApp http://127.0.0.1:8000/ 3
```

<details>
<summary>macOS・Linux の場合</summary>

```sh
mvn compile
jsoup="$HOME/.m2/repository/org/jsoup/jsoup/1.18.3/jsoup-1.18.3.jar"
java -cp "target/classes:$jsoup" com.crawler.CrawlerApp http://127.0.0.1:8000/ 3
```

</details>

第1引数は開始 URL、第2引数は最大階層です。開始ページが深さ0です。`0` なら開始ページとその素材だけを取得します。テストサイトの開始 URL は末尾を `/` にそろえてください。

### 3. 保存したページを開く

実行結果の例です。開始ページのパスは一部省略しています。

```text
開始ページ: …/crawl_output2/site-…/127.0.0.1/index.html
ページ: 成功7件、失敗1件 / 素材: 成功6件、失敗0件 / 処理時間: 613ms
```

最初のターミナルで Ctrl+C を押してサーバーを停止し、表示された「開始ページ」のファイルを開きます。右下に「ローカル保存版」と表示されます。保存先は実行ごとに分かれるため、結果を移すときは `site-…` フォルダごとコピーしてください。

終了コードは開始ページを保存できた場合が `0`、保存できなかった場合が `1`、引数に誤りがある場合が `2` です。リンク先や素材の失敗件数は、終了コードが `0` でも集計に表示されます。

## クラス構成と処理の流れ

```mermaid
classDiagram
    direction TB
    CrawlerApp ..> CrawlController
    CrawlController --> BaseProcessor
    CrawlController --> FileDownloader
    BaseProcessor ..> FileDownloader
    BaseProcessor <|-- ImageProcessor
    BaseProcessor <|-- CssProcessor
    BaseProcessor <|-- JsProcessor
    ImageProcessor ..> FileExtension
    CssProcessor ..> FileExtension
```

1. [CrawlerApp](src/main/java/com/crawler/CrawlerApp.java) が引数を検証し、[CrawlController](src/main/java/com/crawler/CrawlController.java) が保存先を作成します。
2. 未訪問のページを jsoup で取得します。[BaseProcessor](src/main/java/com/crawler/BaseProcessor.java) が画像、CSS、JavaScript に共通する URL の解決と参照の書き換えを担当し、[FileDownloader](src/main/java/com/crawler/FileDownloader.java) が素材を保存します。
3. HTML の保存に成功したら URL と保存先を記録し、最大階層に達するまでリンク先を再帰的に巡回します。
4. 巡回が終わってから保存済み HTML を読み直し、取得できたページへのリンクを相対パスに変更します。取得しなかった HTTP/HTTPS のリンクには元の絶対 URL を残します。

## 実装の工夫

### 同じ URL に複数のスレッドが到達したときの重複を防ぐ

`parallelStream()` で巡回すると、別々のリンクから同じページに同時に到達します。`contains()` と `add()` を分けると、両方のスレッドが未訪問と判定する場合があります。そこで、`ConcurrentHashMap.newKeySet()` で作った集合への登録結果をそのまま使います。

```java
if (!visitedUrls.add(url)) return;
```

素材には `ConcurrentHashMap.computeIfAbsent()` を使い、取得結果を URL ごとに共有します。失敗も記録して同じ実行中の再試行を防ぎます。別の階層で既に保存した画像にも、現在の HTML からの相対パスを設定できます。

### 保存に成功したページだけをリンクで結ぶ

並列巡回の途中では、リンク先が実際に保存できるかはまだ分かりません。巡回後にリンクを書き換えることで、404 や階層制限で取得できなかったページを、存在しないローカルファイルに結び付けずに済みます。`#ridge` などのページ内位置は取得時の重複判定から外し、リンクの書き換え時に付け直します。

### 背景画像とクリック時の動作を再現する

- **背景画像**　HTML の `img` だけを調べると、CSS で指定された画像が欠けました。[CssProcessor](src/main/java/com/crawler/CssProcessor.java) で外部 CSS の `url(...)` を抽出し、CSS ファイルの URL を基準に画像を取得します。
- **クリック時の遷移**　新しいタブでは開けても、通常のクリックではサイト側の処理が先に動く場合がありました。[JsProcessor](src/main/java/com/crawler/JsProcessor.java) は保存時にリンクの `onclick` を取り除き、書き換えた `href` で移動できるようにします。
- **不正なリンク**　`javascript:` などを巡回対象から外し、リンクごとに例外を処理します。1件の失敗でほかのリンクの巡回が止まるのを防ぎます。

## 性能比較

同じ7ページと素材6件を対象に、リンク巡回と素材取得の2か所を逐次処理にした版と、通常の並列版を各条件で5回ずつ実行しました。

| ローカルサーバーの条件 | 逐次版の平均 | 並列版の平均 | 平均処理時間の短縮率 |
| --- | ---: | ---: | ---: |
| 追加の待ち時間なし | 580.2 ms | 566.0 ms | 2.4% |
| 各応答に50 ms追加 | 1,361.0 ms | 962.6 ms | 29.3% |

待ち時間を加えた条件では、5回とも並列版の処理時間が短くなりました。追加の待ち時間がない条件では2回、逐次版の方が速くなりました。小規模なサイトで処理時間を比較する際は、通信待ちの長さも結果に影響します。

[全試行の結果と再現手順](docs/benchmark.md) · [測定スクリプト](tools/benchmark.py) · [階層ごとの取得件数](sample-site/README.md)

## 制約と今後の改善

- **巡回範囲**　現在は外部ドメインへのリンクもたどります。アクセス先を確認できるテスト環境で使用してください。改善案として、対象ホストの制限とリクエスト間隔の設定が挙げられます。
- **階層の扱い**　同じページに異なる深さから到達すると、先に登録した経路で巡回します。深い経路で先に到達した場合、より浅い経路からなら取得できた先のページを取りこぼすことがあります。
- **表示の再現範囲**　巡回中に JavaScript は実行しません。動的に追加されるコンテンツやログインを必要とする画面は再現できない場合があります。保存した HTML を開くとスクリプトが動作するため、すべての外部通信が止まる保証はありません。

## 生成 AI の利用範囲

ポートフォリオ向けの改良では、コードの整理と修正、テストサイトと測定スクリプトの作成、動作検証、README の作成に生成 AI（ChatGPT / Codex）を利用しました。掲載した処理時間は同梱のテストサイトを使った実測値です。
