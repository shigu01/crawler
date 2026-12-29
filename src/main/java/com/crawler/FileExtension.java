package com.crawler;

public final class FileExtension {
    private FileExtension() {
    }

    // 拡張子の判別
    public static String getExtension(String url) {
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
