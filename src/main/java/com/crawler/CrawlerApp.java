package com.crawler;

public class CrawlerApp {
    public static void main(String[] args) {
        String startUrl = "https://www.rakuten.co.jp"; // クローリング対象のURL
        int maxDepth = 0; // 最大階層を指定

        CrawlController controller = new CrawlController();
        controller.start(startUrl, maxDepth);
    }
}
