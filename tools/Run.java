import com.sun.net.httpserver.SimpleFileServer;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/** リポジトリのルートで java tools/Run.java を実行する。 */
class Run {
    private static final Path SOURCE = Path.of("src/main/java/com/crawler");
    private static final Path CLASSES = Path.of("target/classes");
    private static final String JAR = "jsoup-1.18.3.jar";
    private static final String URL = "https://repo.maven.apache.org/maven2/org/jsoup/jsoup/1.18.3/" + JAR;
    private static final String SHA256 = "5be1ccd3228ae5fd6eed1bd6d827bac2bc65b91c20e9957d16ea65f739f15302";

    public static void main(String[] args) {
        try {
            if (args.length != 0 && args.length != 2) {
                System.err.println("使い方: java tools/Run.java [開始URL 最大階層]");
                System.exit(2);
            }
            if (!Files.isRegularFile(SOURCE.resolve("CrawlerApp.java"))) {
                throw new IOException("pom.xml のあるフォルダで実行してください。");
            }
            Path jar = jsoup();
            compile(jar);
            int status = args.length == 0 ? demo(jar) : crawl(jar, args[0], args[1]);
            System.exit(status);
        } catch (IOException | InterruptedException | NoSuchAlgorithmException e) {
            System.err.println("起動できませんでした: " + e);
            System.err.println("セットアップと対処方法: docs/setup.md");
            System.exit(1);
        }
    }

    private static Path jsoup() throws IOException, InterruptedException, NoSuchAlgorithmException {
        Path local = Path.of("target", "lib", JAR);
        Path maven = Path.of(System.getProperty("user.home"), ".m2/repository/org/jsoup/jsoup/1.18.3", JAR);
        for (Path file : List.of(local, maven)) {
            if (Files.isRegularFile(file)) {
                verify(Files.readAllBytes(file), file.toString());
                return file;
            }
        }

        System.out.println("jsoup を取得します: " + URL);
        var request = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(30)).build();
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw new IOException("jsoup の取得に失敗しました。HTTP " + response.statusCode());
            }
            verify(response.body(), URL);
            Files.createDirectories(local.getParent());
            Path temp = Files.createTempFile(local.getParent(), "jsoup-", ".tmp");
            try {
                Files.write(temp, response.body());
                return Files.move(temp, local);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }

    private static void verify(byte[] data, String source) throws IOException, NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(data);
        if (!SHA256.equals(HexFormat.of().formatHex(hash))) {
            throw new IOException("jsoup の SHA-256 が一致しません: " + source);
        }
    }

    private static void compile(Path jar) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IOException("JDK 21 以上が必要です。");
        Files.createDirectories(CLASSES);
        var options = new ArrayList<>(List.of("--release", "21", "-encoding", "UTF-8",
                "-cp", jar.toString(), "-d", CLASSES.toString()));
        try (var files = Files.list(SOURCE)) {
            files.filter(p -> p.toString().endsWith(".java")).map(Path::toString).forEach(options::add);
        }
        if (compiler.run(null, null, null, options.toArray(String[]::new)) != 0) {
            throw new IOException("コンパイルに失敗したため、実行を中止しました。");
        }
    }

    private static int demo(Path jar) throws IOException, InterruptedException {
        Path site = Path.of("sample-site").toAbsolutePath();
        if (!Files.isRegularFile(site.resolve("index.html"))) {
            throw new IOException("sample-site/index.html が見つかりません。");
        }
        var server = SimpleFileServer.createFileServer(new InetSocketAddress("127.0.0.1", 0),
                site, SimpleFileServer.OutputLevel.NONE);
        server.start();
        try {
            System.out.println("デモでは missing.html の 404 が1件発生します。");
            return crawl(jar, "http://127.0.0.1:" + server.getAddress().getPort() + "/", "3");
        } finally {
            server.stop(0);
            System.out.println("デモ用サーバーを停止しました。");
        }
    }

    private static int crawl(Path jar, String url, String depth) throws IOException, InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = CLASSES + File.pathSeparator + jar;
        return new ProcessBuilder(java, "-cp", classpath, "com.crawler.CrawlerApp", url, depth)
                .inheritIO().start().waitFor();
    }
}
