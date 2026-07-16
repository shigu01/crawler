package com.crawler;

import java.io.BufferedInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;

public class FileDownloader {

    // URLからファイルをダウンロードしてローカルに保存するメソッド(引数：保存したい物のURL、保存先のパス)
    public static boolean downloadFile(String urlStr, Path targetPath) {
        
        try {
            URI uri = new URI(urlStr); // URLをURIに変換
            URL url = uri.toURL(); // URIをURLに変換
            HttpURLConnection conn = (HttpURLConnection) url.openConnection(); // URLに接続

            conn.setConnectTimeout(3000); // サーバーに繋がるまでの制限時間（3秒）
            conn.setReadTimeout(5000); // サーバーからデータを受信するまでの制限時間（5秒）
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");

            conn.setRequestProperty("Referer", "https://www.rakuten.co.jp/");
            conn.setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8");

            int responseCode = conn.getResponseCode(); // HTTPレスポンスコードを取得
            if (responseCode != HttpURLConnection.HTTP_OK) { // レスポンスコードが200(OK)でない場合は失敗
                //System.out.println("サーバーがエラーを返しました (HTTP " + responseCode + "): " + urlStr + "\n");
                return false;
            }

            // try-with-resources
            try (BufferedInputStream in = new BufferedInputStream(conn.getInputStream());
                 FileOutputStream fileOutputStream = new FileOutputStream(targetPath.toFile())) { // 入出力ストリームを開く
                
                byte[] dataBuffer = new byte[1024]; // データを一時的に保存するバッファ
                int bytesRead; // 読み込んだバイト数を保存する変数
                while ((bytesRead = in.read(dataBuffer, 0, 1024)) != -1) { // データを読み込む
                    fileOutputStream.write(dataBuffer, 0, bytesRead); // ファイルに書き込む
                }
            }
            
            return true; // すべて成功したら true を返す

        } catch (URISyntaxException | MalformedURLException e) {
            //System.out.println("URLの形式が正しくありません: " + urlStr + e.getMessage() + "\n");
            return false;
            
        } catch (IOException e) {
            //System.out.println("通信またはファイル保存に失敗しました: " + e.getMessage() + "\n");
            return false;
        }
    }
}