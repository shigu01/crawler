package com.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;

public class CrawlerV2 {
    public static void main(String[] args) throws IOException {
        String targetUrl = "https://www.rakuten.co.jp"; // クローリング対象のURL
        String imgDir = "images"; // 画像保存用のフォルダ
        String cssDir = "css"; // CSS保存用のフォルダ
        String jsDir = "js"; // JS保存用のフォルダ

        crawl(targetUrl, imgDir, cssDir, jsDir);

    }

    public static void crawl(String targetUrl, String imgDir, String cssDir, String jsDir) throws IOException {
        System.out.println("接続中...");
            Document doc = Jsoup.connect(targetUrl).userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36").get(); //対象URLに接続してHTMLを取得

            System.out.println("成功、リソースをダウンロード中...\n");

            //画像のダウンロードと書き換え
            ImageProcessor imageProcessor = new ImageProcessor(imgDir);
            imageProcessor.processImage(doc);

            //CSSのダウンロードと書き換え
            CssProcessor cssProcessor = new CssProcessor(cssDir);
            cssProcessor.processCss(doc);

            //JSのダウンロードと書き換え
            JsProcessor jsProcessor = new JsProcessor(jsDir);
            jsProcessor.processJs(doc);

            //HTMLの保存
            Path htmlPath = Paths.get("index.html"); // 保存するHTMLファイルのパスを生成
            Files.writeString(htmlPath, doc.outerHtml(), StandardCharsets.UTF_8); // HTML全体を文字列として保存

            System.out.println("\nクローリング完了");
            //保存したファイルのパスを表示
            System.out.println("・HTML: " + htmlPath.toAbsolutePath());
            System.out.println("・CSS: " + Paths.get(cssDir).toAbsolutePath());
            System.out.println("・JS: " + Paths.get(jsDir).toAbsolutePath());
            System.out.println("・IMAGE: " + Paths.get(imgDir).toAbsolutePath());
    }
}