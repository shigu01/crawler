package com.crawler;

import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public abstract class BaseProcessor {
    protected final String folderName;

    public BaseProcessor(String folderName) {
        this.folderName = folderName;
    }

    // 共通の処理フロー
    public void process(Document doc, Path pageDir, FileDownloader downloader) {
        Path saveDir = pageDir.resolve(folderName);
        try {
            Files.createDirectories(saveDir);
        } catch (IOException e) {
            System.err.println(saveDir + "フォルダの作成に失敗: " + e.getMessage() + "\n");
            return;
        }

        Elements elements = doc.select(getSelector());

        elements.parallelStream().forEach(element -> {
            String url = element.absUrl(getUrlAttribute());
            if (shouldSkip(url)) {
                return;
            }

            int hash = url.indexOf('#');
            String fragment = hash < 0 ? "" : url.substring(hash);
            String resource = hash < 0 ? url : url.substring(0, hash);
            Optional<Path> saved = downloader.downloadFile(resource, saveDir, getFilePrefix(), getExtension(resource));
            if (saved.isPresent()) {
                Path path = saved.get();
                postDownloadProcess(url, path, path.getParent(), downloader);

                // 別ページで保存済みの素材も、現在のページからの相対パスで参照する。
                synchronized (doc) {
                    element.attr(getUrlAttribute(), pageDir.relativize(path).toString().replace('\\', '/') + fragment);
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
    protected void postDownloadProcess(String originalUrl, Path localFilePath, Path saveDir, FileDownloader downloader) {
    }

    protected void postProcess(Document doc) {
    }
}
