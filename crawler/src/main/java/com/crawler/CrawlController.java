package com.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

public class CrawlController {
    private final Set<String> visitedUrls = new HashSet<>(); // 訪問済みURLのセット

    private final String startDomain; // 外部サイトへのリンクを判断するためのドメイン情報
    private final String baseOutputDir = "crawl_output"; // V2の全データ保存先ルート

    public CrawlController(String startUrl) {
        // 開始URLからドメインを抜き出して記憶
        this.startDomain = getDomain(startUrl);
    }

    public void start(String startUrl, int maxDepth) {
        System.out.println("クローリングを開始します。最大階層: " + maxDepth);
        crawl(startUrl, 1, maxDepth); // 最初の深さ1でクローリング開始
        System.out.println("\nすべての巡回クローリングが完了しました。");
    }

    public void crawl(String url, int currentDepth, int maxDepth) {
        if (currentDepth > maxDepth) return; // 深さ制限を超えたら終了
        if (visitedUrls.contains(url)) return; // すでに訪問したURLはスキップ
        if (!url.contains(startDomain)) return; // 外部サイトへのリンクはスキップ

        System.out.println("[" + currentDepth + "/" + maxDepth + "] クローリング中: " + url);
        visitedUrls.add(url); // 訪問済みURLに追加

        try {
            Document doc = Jsoup.connect(url).userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36").get();

            // ページごとにフォルダを作成
            String pageId = "page_" + visitedUrls.size(); 
            String pageDir = baseOutputDir + "/" + pageId;
            Files.createDirectories(Paths.get(pageDir));

            // 画像、CSS、JSの処理
            new ImageProcessor(pageDir + "/images").processImage(doc);
            new CssProcessor(pageDir + "/css").processCss(doc);
            new JsProcessor(pageDir + "/js").processJs(doc);

            // このページのHTMLを保存
            System.out.println("\nHTMLを保存中: " + pageDir + "/index.html");
            Path htmlPath = Paths.get(pageDir + "/index.html");
            Files.writeString(htmlPath, doc.outerHtml(), StandardCharsets.UTF_8);
            System.out.println("\n保存成功: " + htmlPath);

            // 次のリンクを再帰的にクローリング
            crawlLinks(doc, currentDepth, maxDepth);

        } catch (IOException e) {
            System.out.println("ページの取得または保存に失敗したためスキップします: " + url);
        }
    }

    private String getDomain(String urlStr) {
        try {
            java.net.URI uri = new java.net.URI(urlStr); // URLをURIに変換
            String host = uri.getHost(); // ドメイン部分を取得
            
            return host != null ? host : "";
        } catch (java.net.URISyntaxException e) {
            // URLの形式がおかしい場合は空文字を返す
            return "";
        }
    }

    private void crawlLinks(Document doc, int currentDepth, int maxDepth) {
        Elements links = doc.select("a[href]");
        for (Element link : links) {
            String nextUrl = link.absUrl("href");

            // URLの末尾にある「#」以降（ページ内リンク）をカット
            if (nextUrl.contains("#")) {
                nextUrl = nextUrl.substring(0, nextUrl.indexOf("#"));
            }

            // URLが空でなければ、crawlを「深さ + 1」にして呼び出す
            if (!nextUrl.isEmpty()) {
                crawl(nextUrl, currentDepth + 1, maxDepth);
            }
        }
    }
}
