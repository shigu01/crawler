package com.crawler;

import java.io.BufferedInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class FileDownloader {

    private final Map<String, Optional<Path>> results = new ConcurrentHashMap<>();

    // 一度取得した素材は保存先を再利用し、失敗した場合も同じURLへの再試行を防ぐ。
    public Optional<Path> downloadFile(String url, Path dir, String prefix, String extension) {
        return results.computeIfAbsent(url, key -> save(key, dir, prefix, extension));
    }

    public long successCount() {
        return results.values().stream().filter(Optional::isPresent).count();
    }

    public long failureCount() {
        return results.size() - successCount();
    }

    private Optional<Path> save(String urlStr, Path dir, String prefix, String extension) {
        HttpURLConnection conn = null;
        try {
            URI uri = new URI(urlStr); // URLをURIに変換
            if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme())) {
                throw new IllegalArgumentException("HTTP/HTTPS以外の通信");
            }
            URL url = uri.toURL(); // URIをURLに変換
            conn = (HttpURLConnection) url.openConnection(); // URLに接続

            conn.setConnectTimeout(3000); // サーバーに繋がるまでの制限時間（3秒）
            conn.setReadTimeout(5000); // サーバーからデータを受信するまでの制限時間（5秒）
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");

            conn.setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8");

            int responseCode = conn.getResponseCode(); // HTTPレスポンスコードを取得
            if (responseCode != HttpURLConnection.HTTP_OK) { // レスポンスコードが200(OK)でない場合は失敗
                throw new IOException("HTTP " + responseCode);
            }

            // URLが違う素材は別名で保存し、ファイル名の衝突を避ける。
            String suffix = extension.matches("\\.[a-zA-Z0-9]{1,12}") ? extension : ".bin";
            Path targetPath = Files.createTempFile(dir, prefix, suffix);

            try (BufferedInputStream in = new BufferedInputStream(conn.getInputStream());
                 FileOutputStream fileOutputStream = new FileOutputStream(targetPath.toFile())) { // 入出力ストリームを開く

                byte[] dataBuffer = new byte[1024]; // データを一時的に保存するバッファ
                int bytesRead; // 読み込んだバイト数を保存する変数
                while ((bytesRead = in.read(dataBuffer, 0, 1024)) != -1) { // データを読み込む
                    fileOutputStream.write(dataBuffer, 0, bytesRead); // ファイルに書き込む
                }
            }

            return Optional.of(targetPath);

        } catch (URISyntaxException | IOException | RuntimeException e) {
            System.err.println("素材の取得・保存失敗: " + urlStr + " (" + e + ")");
            return Optional.empty();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
