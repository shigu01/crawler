package com.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import java.io.BufferedInputStream;
import java.io.FileOutputStream;
//import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class CrawlerV2 {
    public static void main(String[] args) {
        String targetUrl = "https://www.rakuten.co.jp"; // クローリング対象のURL
        String imgDir = "images"; // 画像保存用のフォルダ
        String cssDir = "css"; // CSS保存用のフォルダ

        try {
            //フォルダの作成
            Files.createDirectories(Paths.get(imgDir));
            Files.createDirectories(Paths.get(cssDir));

            System.out.println("接続中...");
            Document doc = Jsoup.connect(targetUrl).get(); //対象URLに接続してHTMLを取得

            System.out.println("成功、リソースをダウンロード中...\n");

            //画像のダウンロードと書き換え
            System.out.println("---[画像]---");
            Elements images = doc.select("img"); // imgタグを全て取得
            int imgCount = 1;
            for (Element img : images) {
                String imageUrl = img.absUrl("src"); // 絶対URLを取得
                if (imageUrl.isEmpty() || imageUrl.startsWith("data:")) continue; // srcが空、もしくはdata URIの場合はスキップ

                // 拡張子の判別
                String ext = ".png";
                if (imageUrl.contains(".")) {
                    ext = imageUrl.substring(imageUrl.lastIndexOf(".")); // 拡張子を取得
                    if (ext.contains("?")) {
                        ext = ext.substring(0, ext.indexOf("?")); // クエリパラメータがある場合は除去
                    }
                }

                String localFileName = "image_" + imgCount + ext; // ローカルファイル名を生成
                Path localFilePath = Paths.get(imgDir, localFileName); // ローカルファイルのパスを生成

                System.out.println("IMAGE [" + imgCount + "/" + images.size() + "] ダウンロード中: " + imageUrl);
                boolean success = downloadFile(imageUrl, localFilePath); // 画像をダウンロードしてローカルに保存

                if (success) {
                    //HTML内の src をローカルパスに書き換え
                    img.attr("src", imgDir + "/" + localFileName);
                    imgCount++;
                }
                //Thread.sleep(100); // サーバーへの負荷を減らすために少し待機
            }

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
                boolean success = downloadFile(cssUrl, localFilePath); // CSSをダウンロードしてローカルに保存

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

        } catch (Exception e) {
            System.out.println("エラーが発生しました。");
            e.printStackTrace();
        }
    }

    // URLからファイルをダウンロードしてローカルに保存するメソッド(引数：保存したい物のURL、保存先のパス)
    private static boolean downloadFile(String urlStr, Path targetPath) {
        try {
            URI uri = new URI(urlStr); // URLをURIに変換 (URIの方が厳密な構文チェックを行う)
            URL url = uri.toURL(); // URIをURLに変換
            HttpURLConnection conn = (HttpURLConnection) url.openConnection(); // URLに接続
            
            int responseCode = conn.getResponseCode(); // HTTPレスポンスコードを取得
            if (responseCode != HttpURLConnection.HTTP_OK) { // レスポンスコードが200(OK)でない場合は失敗とみなす
                return false;
            }

            try (BufferedInputStream in = new BufferedInputStream(conn.getInputStream());
                 FileOutputStream fileOutputStream = new FileOutputStream(targetPath.toFile())) { // 入力ストリームと出力ストリームを開く
                byte[] dataBuffer = new byte[1024]; // データを一時的に保存するバッファ
                int bytesRead; // 読み込んだバイト数を保存する変数
                while ((bytesRead = in.read(dataBuffer, 0, 1024)) != -1) { // データを読み込む。読み込むデータがなくなるまでループ
                    fileOutputStream.write(dataBuffer, 0, bytesRead); // 読み込んだデータをファイルに書き込む
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}