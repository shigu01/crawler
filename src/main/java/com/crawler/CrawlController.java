package com.crawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class CrawlController {
    private static final String BASE_OUTPUT_DIR = "crawl_output2";

    private final Set<String> visitedUrls = ConcurrentHashMap.newKeySet();

    private final Map<String, Path> savedPages = new ConcurrentHashMap<>();
    private Path outputDir;
    private FileDownloader downloader;

    private final List<BaseProcessor> processors = List.of(
        new ImageProcessor(),
        new CssProcessor(),
        new JsProcessor()
    );

    public boolean start(String startUrl, int maxDepth) {
        long startTime = System.nanoTime();
        visitedUrls.clear();
        savedPages.clear();
        downloader = new FileDownloader();
        try {
            Path root = Files.createDirectories(Path.of(BASE_OUTPUT_DIR));
            outputDir = Files.createTempDirectory(root, "site-");
        } catch (IOException e) {
            System.err.println("保存先の作成に失敗: " + e.getMessage());
            return false;
        }

        System.out.println("クローリングを開始します。最大階層: " + maxDepth);
        crawl(startUrl, 0, maxDepth); // 最初の深さ0でクローリング開始
        // 他のスレッドの保存が終わってから、取得できたリンクだけを書き換える。
        savedPages.forEach(this::rewriteLinks);

        Path entry = savedPages.get(withoutFragment(startUrl));
        if (entry != null) System.out.println("開始ページ: " + entry.toAbsolutePath());
        System.out.printf("ページ: 成功%d件、失敗%d件 / 素材: 成功%d件、失敗%d件 / 処理時間: %dms%n",
            savedPages.size(), visitedUrls.size() - savedPages.size(),
            downloader.successCount(), downloader.failureCount(),
            (System.nanoTime() - startTime) / 1_000_000);
        return entry != null;
    }

    private void crawl(String url, int currentDepth, int maxDepth) {
        if (currentDepth > maxDepth) return; // 深さ制限を超えたら終了
        url = withoutFragment(url);
        if (!visitedUrls.add(url)) return; // 重複判定と登録を一度に行う

        System.out.println("[" + currentDepth + "/" + maxDepth + "] クローリング中: " + url);

        try {
            Document doc = Jsoup.connect(url).userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36").get();

            // ページごとにフォルダを作成
            Path htmlPath = getLocalHtmlPath(url);
            Path pageDir = htmlPath.getParent(); // 親フォルダのパスを取得
            Files.createDirectories(pageDir);

            // 画像、CSS、JSの処理
            for (BaseProcessor processor : processors) {
                processor.process(doc, pageDir, downloader);
            }

            // 同じ保存先になる別のURL（クエリ違いなど）で上書きしない。
            doc.charset(StandardCharsets.UTF_8);
            String html = doc.outerHtml();
            try {
                Files.writeString(htmlPath, html, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            } catch (FileAlreadyExistsException e) {
                htmlPath = Files.createTempFile(pageDir, "page-", ".html");
                Files.writeString(htmlPath, html, StandardCharsets.UTF_8);
            }
            savedPages.put(url, htmlPath);
            System.out.println("保存成功: " + url + " -> " + htmlPath);
            crawlLinks(doc, currentDepth, maxDepth);

        } catch (IOException | RuntimeException e) {
            System.err.println("ページの取得・保存失敗: " + url + " (" + e + ")");
        }
    }

    private String withoutFragment(String url) {
        int hash = url.indexOf('#');
        if (hash >= 0) url = url.substring(0, hash);
        // ホスト名だけの開始URLと、末尾に / があるリンクを同一視する。
        return url.matches("(?i)https?://[^/?]+") ? url + "/" : url;
    }

    private Path getLocalHtmlPath(String urlStr) {
        URI uri = URI.create(urlStr);
        if (uri.getHost() == null) throw new IllegalArgumentException("ホスト名がありません");
        Path hostDir = outputDir.resolve(uri.getHost().replace(':', '_'));

        String pathStr = uri.getPath(); // パス部分を取得
        // パスが空、またはスラッシュだけの場合は index.html にする
        if (pathStr == null || pathStr.isEmpty() || pathStr.equals("/")) {
            pathStr = "/index.html";
        } else if (pathStr.endsWith("/")) {
            pathStr += "index.html";
        } else if (!pathStr.contains(".")) {
            // 拡張子（.htmlなど）がない場合は、ディレクトリとみなして末尾に /index.html を付与
            pathStr += "/index.html";
        }

        // パスの先頭にスラッシュがある場合は削除して、ローカルのパスとして扱う
        if (pathStr.startsWith("/")) {
            pathStr = pathStr.substring(1);
        }

        Path path = hostDir.resolve(pathStr).normalize();
        if (!path.startsWith(hostDir)) {
            throw new IllegalArgumentException("保存先の範囲外です");
        }
        return path;
    }

    private void crawlLinks(Document doc, int currentDepth, int maxDepth) {
        if (currentDepth >= maxDepth) return;
        Elements links = doc.select("a[href]");
        links.parallelStream().forEach(link -> {
            try {
                String nextUrl = link.absUrl("href");
                if (nextUrl.startsWith("http://") || nextUrl.startsWith("https://")) {
                    crawl(nextUrl, currentDepth + 1, maxDepth);
                }
            } catch (RuntimeException e) {
                System.err.println("リンク処理失敗: " + link.attr("href") + " (" + e + ")");
            }
        });
    }

    private void rewriteLinks(String url, Path htmlPath) {
        try {
            Document doc = Jsoup.parse(htmlPath.toFile(), "UTF-8", url);
            for (Element link : doc.select("a[href]")) {
                String absolute = link.absUrl("href");
                Path target = savedPages.get(withoutFragment(absolute));
                if (target == null) {
                    // 取得しなかったページには存在しないローカルパスを設定しない。
                    if (absolute.startsWith("http://") || absolute.startsWith("https://")) {
                        link.attr("href", absolute);
                    }
                    continue;
                }

                String relative = htmlPath.getParent().relativize(target).toString().replace('\\', '/');
                int hash = absolute.indexOf('#');
                link.attr("href", relative + (hash < 0 ? "" : absolute.substring(hash)));
            }
            doc.select("base[href]").removeAttr("href");
            Files.writeString(htmlPath, doc.outerHtml(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            System.err.println("リンク書き換え失敗: " + url + " (" + e + ")");
        }
    }
}
