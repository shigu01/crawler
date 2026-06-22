package com.crawler;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class CssProcessor {
    private final String saveDir;

    public CssProcessor(String saveDir) {
        this.saveDir = saveDir;
    }

    public void processCss(Document doc) {
        //フォルダの作成
        try {
            Files.createDirectories(Paths.get(saveDir));

        } catch (IOException e) {
            System.out.println("imagesフォルダの作成に失敗: " + e.getMessage() + "\n");
            return;
        }

        Elements links = doc.select("link[rel=stylesheet]"); // linkタグのうち、rel="stylesheet"のものを全て取得
        int cssCount = 1;

        System.out.println("---[CSS]---");
        for (Element link : links) {
            String cssUrl = link.absUrl("href"); // 絶対URLを取得
            if (cssUrl.isEmpty()) continue; // hrefが空の場合はスキップ

            String localFileName = "style_" + cssCount + ".css"; // ローカルファイル名を生成
            Path localFilePath = Paths.get(saveDir, localFileName); // ローカルファイルのパスを生成

            System.out.println("CSS [" + cssCount + "/" + links.size() + "] ダウンロード中: " + cssUrl);
            boolean success = FileDownloader.downloadFile(cssUrl, localFilePath); // CSSをダウンロードしてローカルに保存

            if (success) {
                //HTML内の href をローカルパスに書き換え
                System.out.println("ダウンロード成功: " + localFilePath + " に保存\n");
                link.attr("href", saveDir + "/" + localFileName);
                cssCount++;
            }
        }

    }
    
    
}
