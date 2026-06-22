package com.crawler;

import java.io.IOException;

public class CrawlerV2 {
    public static void main(String[] args) throws IOException {
        String startUrl = "https://www.rakuten.co.jp"; // クローリング対象のURL
        int maxDepth = 1; // 最大階層を指定

        CrawlController controller = new CrawlController(startUrl);
        controller.start(startUrl, maxDepth);
    }
}