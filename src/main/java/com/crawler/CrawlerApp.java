package com.crawler;

import java.net.URI;

public class CrawlerApp {
    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("使い方: CrawlerApp <開始URL> <最大階層（開始ページは0）>");
            System.exit(2);
        }

        int maxDepth;
        try {
            URI start = URI.create(args[0]);
            maxDepth = Integer.parseInt(args[1]);
            if (!("http".equalsIgnoreCase(start.getScheme()) || "https".equalsIgnoreCase(start.getScheme()))
                    || start.getHost() == null || start.getPort() == 0 || start.getPort() > 65535 || maxDepth < 0) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            System.err.println("HTTPまたはHTTPSのURLと、0以上の整数を指定してください。");
            System.exit(2);
            return;
        }

        CrawlController controller = new CrawlController();
        if (!controller.start(args[0], maxDepth)) {
            System.exit(1);
        }
    }
}
