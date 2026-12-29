const saved = location.protocol === "file:";
document.getElementById("mode").textContent = saved ? "ローカル保存版" : "HTTP 配信版";

const toggle = document.getElementById("toggle");
if (toggle) {
  const message = document.getElementById("message");
  toggle.addEventListener("click", () => {
    message.hidden = !message.hidden;
    toggle.setAttribute("aria-expanded", String(!message.hidden));
    toggle.textContent = message.hidden ? "動作確認メッセージを表示" : "動作確認メッセージを隠す";
  });
}
