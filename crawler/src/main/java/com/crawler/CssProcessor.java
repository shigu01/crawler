package com.crawler;

import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
            System.out.println("cssフォルダの作成に失敗: " + e.getMessage() + "\n");
            return;
        }

        Elements links = doc.select("link[rel=stylesheet]"); // linkタグのうち、rel="stylesheet"のものを全て取得

        //System.out.println("---[CSS]---");
        links.parallelStream().forEach(link -> {
            String cssUrl = link.absUrl("href"); // 絶対URLを取得
            if (cssUrl.isEmpty()) return; // hrefが空の場合はスキップ

            String localFileName = "style_" + Math.abs(cssUrl.hashCode()) + ".css"; // ローカルファイル名を生成
            Path localFilePath = Paths.get(saveDir, localFileName); // ローカルファイルのパスを生成

            //System.out.println("CSS [" + Math.abs(cssUrl.hashCode()) + "] ダウンロード中: " + cssUrl);
            boolean success = FileDownloader.downloadFile(cssUrl, localFilePath); // CSSをダウンロードしてローカルに保存

            if (success) {
                //System.out.println("ダウンロード成功: " + localFilePath + " に保存");
                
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
                            Path assetLocalPath = Paths.get(saveDir, assetFileName);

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

                // HTML内の href をローカルパスに書き換え
                synchronized (doc) { 
                    link.attr("href",  "css/" + localFileName);
                }
            }
        });
    } 
}
