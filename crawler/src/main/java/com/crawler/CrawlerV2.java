package com.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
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

            //Files.createDirectories(Paths.get(cssDir));

            System.out.println("接続中...");
            Document doc = Jsoup.connect(targetUrl).get(); //対象URLに接続してHTMLを取得

            System.out.println("成功、リソースをダウンロード中...\n");

            //画像のダウンロードと書き換え
            ImageProcessor imageProcessor = new ImageProcessor(imgDir);
            imageProcessor.processImage(doc);

            //CSSのダウンロードと書き換え
            System.out.println("---[CSS]---");
            Elements links = doc.select("link[rel=stylesheet]"); // linkタグのうち、rel="stylesheet"のものを全て取得
            int cssCount = 1;
            for (Element link : links) {
                String cssUrl = link.absUrl("href"); // 絶対URLを取得
                if (cssUrl.isEmpty()) continue; // hrefが空の場合はスキップ

                String localFileName = "style_" + cssCount + ".css"; // ローカルファイル名を生成
                Path localFilePath = Paths.get(cssDir, localFileName); // ローカルファイルのパスを生成

                System.out.println("CSS [" + cssCount + "/" + links.size() + "] ダウンロード中: " + cssUrl);
                boolean success = FileDownloader.downloadFile(cssUrl, localFilePath); // CSSをダウンロードしてローカルに保存

                if (success) {
                    //HTML内の href をローカルパスに書き換え
                    link.attr("href", cssDir + "/" + localFileName);
                    cssCount++;
                }
                //Thread.sleep(100);
            }

            //HTMLの保存
            Path htmlPath = Paths.get("index.html"); // 保存するHTMLファイルのパスを生成
            Files.writeString(htmlPath, doc.outerHtml(), StandardCharsets.UTF_8); // HTML全体を文字列として保存

            System.out.println("\nクローリング完了");
            //保存したファイルのパスを表示
            System.out.println("・HTML: " + htmlPath.toAbsolutePath());
            System.out.println("・CSS: " + Paths.get(cssDir).toAbsolutePath());
            System.out.println("・IMAGE: " + Paths.get(imgDir).toAbsolutePath());

        
    }
}