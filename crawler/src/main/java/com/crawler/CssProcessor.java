package com.crawler;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CssProcessor extends BaseProcessor {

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
    protected void postDownloadProcess(String cssUrl, Path localFilePath, Path saveDir) {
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
                if (extractedUrl.startsWith("data:")) {
                    matcher.appendReplacement(modifiedCss, Matcher.quoteReplacement(matcher.group(0)));
                    continue;
                }

                try {
                    // 相対URLを絶対URLに変換
                    String absoluteAssetUrl = baseUri.resolve(extractedUrl).toString();
                    
                    // アセット用のローカルファイル名を生成
                    String assetFileName = "asset_" + Math.abs(absoluteAssetUrl.hashCode()) + FileExtention.IdentifyFileExtention(absoluteAssetUrl);
                    Path assetLocalPath = saveDir.resolve(assetFileName);

                    //System.out.println("CSSアセット取得中: " + absoluteAssetUrl);
                    if (FileDownloader.downloadFile(absoluteAssetUrl, assetLocalPath)) {
                        // ダウンロードに成功したら、CSS内のパスを同じフォルダ内のローカル名に書き換える
                        String replacement = "url('" + assetFileName + "')";
                        matcher.appendReplacement(modifiedCss, Matcher.quoteReplacement(replacement));
                    } else {
                        matcher.appendReplacement(modifiedCss, Matcher.quoteReplacement(matcher.group(0)));
                    }
                } catch (Exception e) {
                    // URLの変換や保存に失敗した場合は元のままにしておく
                    matcher.appendReplacement(modifiedCss, Matcher.quoteReplacement(matcher.group(0)));
                }
            }
            matcher.appendTail(modifiedCss);
            
            // 書き換えた内容でローカルのCSSファイルを上書き保存
            Files.writeString(localFilePath, modifiedCss.toString(), StandardCharsets.UTF_8);

        } catch (Exception e) {
            //System.out.println("CSS内部の解析・書き換えに失敗しました: " + e.getMessage());
        }
    }
}
