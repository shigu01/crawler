"""同梱サイトで逐次版と並列版を比較する。必要なものは JDK 21 以上、jsoup、Python 3.10 以上。"""

from collections import Counter
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import os
from pathlib import Path
import re
from statistics import mean
import subprocess
from tempfile import TemporaryDirectory
from threading import Lock, Thread
from time import sleep

ROOT = Path(__file__).resolve().parents[1]
SITE = ROOT / "sample-site"
JSOUP = ROOT / "target/lib/jsoup-1.18.3.jar"
if not JSOUP.is_file():
    JSOUP = Path.home() / ".m2/repository/org/jsoup/jsoup/1.18.3/jsoup-1.18.3.jar"
MODES = ("逐次", "並列")
TRIALS = 5
PAGES = ["/", "/about.html", "/guide/index.html", "/guide/tips.html",
         "/products/item1.html", "/products/item2.html", "/products/item3.html"]
ASSETS = ["/css/style.css", "/js/site.js", "/images/dots.svg",
          "/images/ridge.svg", "/images/reef.svg", "/images/orbit.svg"]
EXPECTED = Counter((url, 200) for url in PAGES + ASSETS)
EXPECTED[("/missing.html", 404)] = 1


class Handler(SimpleHTTPRequestHandler):
    def do_GET(self):
        if self.server.delay_ms:
            sleep(self.server.delay_ms / 1000)
        super().do_GET()

    def log_request(self, code, size="-"):
        with self.server.lock:
            self.server.requests.append((self.path, int(code)))

    def log_message(self, *args):
        pass  # 想定内の 404 を含む全応答を log_request で検査する。


def jdk(tool):
    home = os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin" / tool) if home else tool


def compile_variant(work, mode):
    # 比較用のソースとクラスは一時領域に置き、リポジトリには書き込まない。
    src = work / mode / "src"
    src.mkdir(parents=True)
    classes = src.parent / "classes"
    changed = []
    for file in sorted((ROOT / "src/main/java").rglob("*.java")):
        text = file.read_text(encoding="utf-8")
        changed.extend([file.name] * text.count(".parallelStream()"))
        if mode == "逐次":
            text = text.replace(".parallelStream()", ".stream()")
        (src / file.name).write_text(text, encoding="utf-8")
    if changed != ["BaseProcessor.java", "CrawlController.java"]:
        raise RuntimeError(f"並列処理の箇所が変わりました。比較条件を確認してください。{changed}")
    subprocess.run([jdk("javac"), "-encoding", "UTF-8",
                    "-cp", JSOUP, "-d", classes, *src.glob("*.java")], check=True)
    return os.pathsep.join([str(classes), str(JSOUP)])


def measure(server, classpath, directory):
    directory.mkdir()
    server.requests.clear()
    url = f"http://127.0.0.1:{server.server_port}/"
    result = subprocess.run(
        [jdk("java"), "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
         "-cp", classpath, "com.crawler.CrawlerApp", url, "3"],
        cwd=directory, capture_output=True, encoding="utf-8", timeout=60,
    )
    summary = re.search(r"ページ: 成功7件、失敗1件 / 素材: 成功6件、失敗0件 / 処理時間: (\d+)ms",
                        result.stdout)
    if result.returncode or not summary or "404" not in result.stderr:
        raise RuntimeError(result.stdout + result.stderr)
    actual = Counter(server.requests)
    if actual != EXPECTED:
        raise RuntimeError(f"リクエスト不足 {EXPECTED - actual} / 余分 {actual - EXPECTED}")
    files = [p for p in (directory / "crawl_output2").rglob("*") if p.is_file()]
    if len(files) != 13 or sum(p.suffix == ".html" for p in files) != 7:
        raise RuntimeError(f"保存ファイルが想定と異なります。{files}")
    return int(summary[1])


def compare(server, work, classpaths, delay):
    server.delay_ms = delay
    times = {mode: [] for mode in MODES}
    print(f"\n各応答への追加待ち時間 {delay} ms")
    for i in range(TRIALS + 1):
        # 最初の1組は予備実行。以降は各組で先に試す方式を入れ替える。
        for mode in (MODES if i % 2 else MODES[::-1]):
            ms = measure(server, classpaths[mode], work / f"{delay}-{i}-{mode}")
            if i:
                times[mode].append(ms)
        if i:
            print(f"{i}回目  逐次 {times['逐次'][-1]} ms  並列 {times['並列'][-1]} ms")
    seq, par = (mean(times[m]) for m in MODES)
    print(f"平均   逐次 {seq:.1f} ms  並列 {par:.1f} ms  逐次比の短縮率 {(1 - par / seq):.1%}")


def main():
    if not JSOUP.is_file():
        raise SystemExit("先に README のデモを実行して jsoup を取得してください。")
    with TemporaryDirectory() as tmp:
        work = Path(tmp)
        classpaths = {mode: compile_variant(work, mode) for mode in MODES}
        handler = partial(Handler, directory=str(SITE))
        with ThreadingHTTPServer(("127.0.0.1", 0), handler) as server:
            server.lock = Lock()
            server.requests = []
            thread = Thread(target=server.serve_forever)
            thread.start()
            try:
                for delay in (0, 50):
                    compare(server, work, classpaths, delay)
            finally:
                server.shutdown()
                thread.join()
    print("\n全試行で7ページ・素材6件を保存し、意図した404は1件。重複取得なし。")


if __name__ == "__main__":
    main()
