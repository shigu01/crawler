package com.crawler;

import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;

public class ImageProcessor {
    private final String saveDir;
    
    public ImageProcessor(String saveDir) {
        this.saveDir = saveDir;
    }

    public void processImage(Document doc) {
        //フォルダの作成
        try {
            Files.createDirectories(Paths.get(saveDir));

        } catch (IOException e) {
            System.out.println("imagesフォルダの作成に失敗: " + e.getMessage() + "\n");
            return;
        }

        Elements images = doc.select("img"); // imgタグを全て取得

        //画像のダウンロードと書き換え
        System.out.println("---[画像]---");
        images.parallelStream().forEach(img -> {
            String imageUrl = img.absUrl("src"); // 絶対URLを取得
            if (imageUrl.isEmpty() || imageUrl.startsWith("data:")) 
            {
                System.out.println("srcが空、もしくはdata URIのためスキップ: " + imageUrl);
                return; // srcが空、もしくはdata URIの場合はスキップ
            }

            //拡張子の判別
            String ext = IdentifyFileExtention(imageUrl);

            String localFileName = "image_" + Math.abs(imageUrl.hashCode()) + ext; // ローカルファイル名を生成
            Path localFilePath = Paths.get(saveDir, localFileName); // ローカルファイルのパスを生成

            System.out.println("IMAGE [" + Math.abs(imageUrl.hashCode()) + "] ダウンロード中: " + imageUrl);
            boolean success = FileDownloader.downloadFile(imageUrl, localFilePath); // 画像をダウンロードしてローカルに保存

            if (success) {
                //HTML内の src をローカルパスに書き換え
                System.out.println("ダウンロード成功: " + localFilePath + " に保存");
                synchronized (doc) { // 同期化してスレッドセーフにする
                    img.attr("src", "images/" + localFileName);
                }
            }
        });
    }

    // 拡張子の判別
    public static String IdentifyFileExtention(String url) {
        // クエリパラメータ（?以降）やハッシュ（#以降）を削除
        String cleanUrl = url.split("\\?")[0].split("#")[0];
        
        // パスの最後のスラッシュ以降（ファイル名部分）を取得
        int lastSlashIndex = cleanUrl.lastIndexOf("/");
        String fileName = (lastSlashIndex >= 0) ? cleanUrl.substring(lastSlashIndex + 1) : cleanUrl;
        
        // ファイル名の中から拡張子を取得
        int lastDotIndex = fileName.lastIndexOf(".");
        if (lastDotIndex > 0) {
            return fileName.substring(lastDotIndex); // 例: .png, .jpg, .svg
        }
        return ".png"; // 拡張子が見つからない場合のデフォルト
    }
}
