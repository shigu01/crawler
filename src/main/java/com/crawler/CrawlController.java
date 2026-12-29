package com.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class CrawlController {
    private static final String BASE_OUTPUT_DIR = "crawl_output2";

    private final Set<String> visitedUrls = ConcurrentHashMap.newKeySet();

    private final List<BaseProcessor> processors = List.of(
        new ImageProcessor(),
        new CssProcessor(),
        new JsProcessor()
    );

    public void start(String startUrl, int maxDepth) {
        System.out.println("クローリングを開始します。最大階層: " + maxDepth);
        crawl(startUrl, 0, maxDepth); // 最初の深さ0でクローリング開始
        System.out.println("\nすべての巡回クローリングが完了しました。");
    }

    public void crawl(String url, int currentDepth, int maxDepth) {
        if (currentDepth > maxDepth) return; // 深さ制限を超えたら終了
        if (visitedUrls.contains(url)) return; // すでに訪問したURLはスキップ
        visitedUrls.add(url); // 訪問済みURLに追加

        System.out.println("[" + currentDepth + "/" + maxDepth + "] クローリング中: " + url);

        try {
            Document doc = Jsoup.connect(url).userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36").get();

            // ページごとにフォルダを作成
            Path htmlPath = getLocalHtmlPath(url);
            Path pageDir = htmlPath.getParent(); // 親フォルダのパスを取得
            Files.createDirectories(pageDir);

            // 画像、CSS、JSの処理
            for (BaseProcessor processor : processors) {
                processor.process(doc, pageDir);
            }

            crawlAndRewriteLinks(doc, url, currentDepth, maxDepth); // リンクの書き換えと次のページのクローリング

            // このページのHTMLを保存
            System.out.println("HTMLを保存中: " + htmlPath);
            Files.writeString(htmlPath, doc.outerHtml(), StandardCharsets.UTF_8);
            System.out.println("保存成功: " + htmlPath + "\n");

        } catch (IOException e) {
            System.out.println("ページの取得または保存に失敗したためスキップします: " + url);
        }
    }

    private Path getLocalHtmlPath(String urlStr) {
        try {
            URI uri = new URI(urlStr); // URLをURIに変換
            String host = uri.getHost(); // ドメイン部分を取得
            if (host == null) {
                host = "unknown_domain"; // ドメインが取得できない場合のデフォルト値
            }

            String pathStr = uri.getPath(); // パス部分を取得
            // パスが空、またはスラッシュだけの場合は index.html にする
            if (pathStr == null || pathStr.isEmpty() || pathStr.equals("/")) {
                pathStr = "/index.html";
            } else if (pathStr.endsWith("/")) {
                pathStr += "index.html";
            } else if (!pathStr.contains(".")) {
                // 拡張子（.htmlなど）がない場合は、ディレクトリとみなして末尾に /index.html を付与
                pathStr += "/index.html";
            }

            // パスの先頭にスラッシュがある場合は削除して、ローカルのパスとして扱う
            if (pathStr.startsWith("/")) {
                pathStr = pathStr.substring(1);
            }

            return Paths.get(BASE_OUTPUT_DIR, host, pathStr); // ベースディレクトリとURLのパスを組み合わせてローカルの保存先パスを生成

        } catch (Exception e) {
            return Paths.get(BASE_OUTPUT_DIR, "error", "error.html");
        }
    }

    private void crawlAndRewriteLinks(Document doc, String currentUrl, int currentDepth, int maxDepth) {
        Elements links = doc.select("a[href]");

        Path currentHtmlPath = getLocalHtmlPath(currentUrl);
        Path currentFolder = currentHtmlPath.getParent(); // 今のHTMLが置かれているフォルダ

        links.parallelStream().forEach(link -> {
            try {
                String nextUrl = link.absUrl("href");

                if (nextUrl.contains("#")) {
                    nextUrl = nextUrl.substring(0, nextUrl.indexOf("#")); // アンカーリンクを削除
                }

                if (nextUrl.isEmpty() || (!nextUrl.startsWith("http://") && !nextUrl.startsWith("https://"))) {
                    return;
                }

                Path nextHtmlPath = getLocalHtmlPath(nextUrl);
                Path relativePath = currentFolder.relativize(nextHtmlPath); // 現在のHTMLから見た、次のHTMLへの相対パスを計算

                // Windows環境のバックスラッシュ(\)を、Web標準のスラッシュ(/)に変換
                String relativeUrlStr = relativePath.toString().replace("\\", "/");

                // HTML内のaタグのhrefを、計算したローカル相対パスに書き換え
                synchronized (doc) {
                    link.attr("href", relativeUrlStr);
                }

                // 次のページのクローリングへ進む
                crawl(nextUrl, currentDepth + 1, maxDepth);
            } catch (Exception e) {
                // このリンクの処理に失敗しても、他のリンクの巡回は続ける。
            }
        });
    }
}
