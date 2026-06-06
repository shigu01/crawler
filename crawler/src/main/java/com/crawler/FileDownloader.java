package com.crawler;

import java.io.BufferedInputStream;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Path;

public class FileDownloader {

    // URLからファイルをダウンロードしてローカルに保存するメソッド(引数：保存したい物のURL、保存先のパス)
    public static boolean downloadFile(String urlStr, Path targetPath) {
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
