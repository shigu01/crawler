package com.crawler;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CssProcessor extends BaseProcessor {

    private final Set<Path> processed = ConcurrentHashMap.newKeySet();

    public CssProcessor() {
        super("css");
    }

    @Override
    protected String getSelector() {
        return "link[rel=stylesheet]";
    }

    @Override
    protected String getUrlAttribute() {
        return "href";
    }

    @Override
    protected String getFilePrefix() {
        return "style_";
    }

    @Override
    protected String getExtension(String url) {
        return ".css";
    }

    @Override
    protected void postDownloadProcess(String cssUrl, Path localFilePath, Path saveDir, FileDownloader downloader) {
        if (!processed.add(localFilePath)) return; // 共有するCSSの書き換えは1回だけ
        try {
            String cssContent = Files.readString(localFilePath, StandardCharsets.UTF_8);

            // url(...) で囲まれたURLを抽出する正規表現
            Pattern pattern = Pattern.compile("url\\(['\"]?(.*?)['\"]?\\)");
            Matcher matcher = pattern.matcher(cssContent);
            StringBuffer modifiedCss = new StringBuffer();

            URI baseUri = new URI(cssUrl); // CSS内の相対パスを絶対URLに変換するためのベース

            while (matcher.find()) {
                String extractedUrl = matcher.group(1).trim(); //不要な空白を削除

                // data:URI（Base64などの埋め込みデータ）はダウンロード不要なのでスキップ
                if (extractedUrl.isEmpty() || extractedUrl.startsWith("#") || extractedUrl.startsWith("data:")) {
                    matcher.appendReplacement(modifiedCss, Matcher.quoteReplacement(matcher.group(0)));
                    continue;
                }

                try {
                    // 相対URLを絶対URLに変換
                    String absoluteAssetUrl = baseUri.resolve(extractedUrl).toString();

                    int hash = absoluteAssetUrl.indexOf('#');
                    String fragment = hash < 0 ? "" : absoluteAssetUrl.substring(hash);
                    if (hash >= 0) absoluteAssetUrl = absoluteAssetUrl.substring(0, hash);
                    Optional<Path> saved = downloader.downloadFile(absoluteAssetUrl, saveDir, "asset_",
                        FileExtension.getExtension(absoluteAssetUrl));
                    if (saved.isPresent()) {
                        String relative = saveDir.relativize(saved.get()).toString().replace('\\', '/');
                        String replacement = "url('" + relative + fragment + "')";
                        matcher.appendReplacement(modifiedCss, Matcher.quoteReplacement(replacement));
                    } else {
                        matcher.appendReplacement(modifiedCss, Matcher.quoteReplacement(matcher.group(0)));
                    }
                } catch (Exception e) {
                    System.err.println("CSS内の参照処理失敗: " + extractedUrl + " (" + e + ")");
                    matcher.appendReplacement(modifiedCss, Matcher.quoteReplacement(matcher.group(0)));
                }
            }
            matcher.appendTail(modifiedCss);

            // 書き換えた内容でローカルのCSSファイルを上書き保存
            Files.writeString(localFilePath, modifiedCss.toString(), StandardCharsets.UTF_8);

        } catch (Exception e) {
            System.err.println("CSS書き換え失敗: " + cssUrl + " (" + e + ")");
        }
    }
}
