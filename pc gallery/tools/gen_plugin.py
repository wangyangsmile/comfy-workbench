"""从 ../album-shelf-demo.html 生成 ComfyUI 插件 comfyui-WYGZT 的 web/style.css 与 web/app.js。

用法（任意目录）:  python tools/gen_plugin.py
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent          # pc gallery/
SRC = ROOT / "album-shelf-demo.html"
OUT = ROOT.parent / "comfyui-WYGZT" / "web"            # 统一插件源码（custom_nodes 用 junction 指过来）

html = SRC.read_text(encoding="utf-8")
css = re.search(r"<style>(.*?)</style>", html, re.S).group(1)
js = re.search(r"<script>(.*?)</script>", html, re.S).group(1)

# 插件版走同源相对路径（/gallery 由 ComfyUI 提供），不需要绝对 API_BASE
js = js.replace(
    "const API_BASE=(localStorage.getItem('albumShelf.apiBase')||'http://127.0.0.1:8188');",
    "const API_BASE='';   // 插件版：与 ComfyUI /gallery 同源",
)

OUT.mkdir(parents=True, exist_ok=True)
(OUT / "style.css").write_text(css, encoding="utf-8")
(OUT / "app.js").write_text(js, encoding="utf-8")
print("style.css", len(css), "app.js", len(js))
