package com.crawler;

import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public abstract class BaseProcessor {
    protected final String folderName;

    public BaseProcessor(String folderName) {
        this.folderName = folderName;
    }

    // 共通の処理フロー
    public void process(Document doc, Path pageDir) {
        Path saveDir = pageDir.resolve(folderName);
        try {
            Files.createDirectories(saveDir);
        } catch (IOException e) {
            System.out.println(folderName + "フォルダの作成に失敗: " + e.getMessage() + "\n");
            return;
        }

        Elements elements = doc.select(getSelector());

        elements.parallelStream().forEach(element -> {
            String url = element.absUrl(getUrlAttribute());
            if (shouldSkip(url)) {
                return;
            }

            String ext = getExtension(url);
            String localFileName = getFilePrefix() + Math.abs(url.hashCode()) + ext;
            Path localFilePath = saveDir.resolve(localFileName);

            boolean success = FileDownloader.downloadFile(url, localFilePath);

            if (success) {
                // ダウンロード後の個別処理（必要に応じて子クラスでオーバーライド）
                postDownloadProcess(url, localFilePath, saveDir);

                // HTML内の属性をローカルパスに書き換え
                synchronized (doc) {
                    element.attr(getUrlAttribute(), folderName + "/" + localFileName);
                }
            }
        });
        // HTML全体に対する後処理（必要に応じて子クラスでオーバーライド）
        postProcess(doc);
    }

    // 子クラスで必ず実装する差分メソッド
    protected abstract String getSelector(); // 例: "img", "link[rel=stylesheet]", "script[src]"
    protected abstract String getUrlAttribute(); // 例: "src", "href"
    protected abstract String getFilePrefix(); // 例: "image_", "style_", "script_"
    protected abstract String getExtension(String url); // 例: ".jpg", ".css", ".js"

    // スキップ条件（オーバーライド可能）
    protected boolean shouldSkip(String url) {
        return url.isEmpty() || url.startsWith("data:");
    }

    // ダウンロード完了後の追加処理用フックメソッド
    protected void postDownloadProcess(String originalUrl, Path localFilePath, Path saveDir) {
    }

    protected void postProcess(Document doc) {
    }
}
