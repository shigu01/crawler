package com.crawler;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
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
            System.out.println("imagesフォルダの作成に失敗: " + e.getMessage() + "\n");
            return;
        }

        Elements scripts = doc.select("script[src]"); //[src]を付けることで、外部JSファイルを読み込んでいるタグだけを抽出する
        int jsCount = 1;

        System.out.println("\n--- [JavaScriptファイルの処理] ---");
        for (Element script : scripts) {
            String jsUrl = script.absUrl("src"); // 絶対URLを取得
            if (jsUrl.isEmpty()) continue; // srcが空の場合はスキップ
 
            // 保存するファイル名を決定
            String localFileName = "script_" + jsCount + ".js";
            Path localFilePath = Paths.get(saveDir, localFileName);

            System.out.println("JS [" + jsCount + "/" + scripts.size() + "] ダウンロード中: " + jsUrl);
            
            boolean success = FileDownloader.downloadFile(jsUrl, localFilePath);

            if (success) {
                // HTML内のパスをローカルの保存先に書き換える
                System.out.println("ダウンロード成功: " + localFilePath + " に保存\n");
                script.attr("src", saveDir + "/" + localFileName);
                jsCount++;
            }
        }
    }

}
