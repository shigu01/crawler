package com.crawler;

import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class JsProcessor {
    private final String saveDir;

    public JsProcessor(String saveDir) {
        this.saveDir = saveDir;
    }

    public void processJs(Document doc) {
        //フォルダの作成
        try {
            Files.createDirectories(Paths.get(saveDir));

        } catch (IOException e) {
            System.out.println("jsフォルダの作成に失敗: " + e.getMessage() + "\n");
            return;
        }

        Elements scripts = doc.select("script[src]"); //[src]を付けることで、外部JSファイルを読み込んでいるタグだけを抽出する

        System.out.println("\n--- [JavaScriptファイルの処理] ---");
        scripts.parallelStream().forEach(script -> {
            String jsUrl = script.absUrl("src"); // 絶対URLを取得
            if (jsUrl.isEmpty()) return; // srcが空の場合はスキップ
 
            // 保存するファイル名を決定
            String localFileName = "script_" + Math.abs(jsUrl.hashCode()) + ".js";
            Path localFilePath = Paths.get(saveDir, localFileName);

            System.out.println("JS [" + Math.abs(jsUrl.hashCode()) + "/" + scripts.size() + "] ダウンロード中: " + jsUrl);
            
            boolean success = FileDownloader.downloadFile(jsUrl, localFilePath);

            if (success) {
                // HTML内のパスをローカルの保存先に書き換える
                System.out.println("ダウンロード成功: " + localFilePath + " に保存\n");
                synchronized (doc) { // 同期化してスレッドセーフにする
                    script.attr("src", saveDir + "/" + localFileName);
                }
            }
        });
    }

}
