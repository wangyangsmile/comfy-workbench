"""从 ../album-shelf-demo.html 生成 ComfyUI 插件 comfyui-WYGZT 的 web/index.html（去掉内联 JS，改用外链）。

用法（任意目录）:  python tools/gen_index.py
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent          # pc gallery/
SRC = ROOT / "album-shelf-demo.html"
OUT = ROOT.parent / "comfyui-WYGZT" / "web" / "index.html"

html = SRC.read_text(encoding="utf-8")
body = re.search(r"<body>(.*?)</body>", html, re.S).group(1)
body = re.sub(r"<script>.*?</script>", "", body, flags=re.S)   # 去掉内联 JS，改用外链 app.js

head = '''<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<base href="/gallery/">
<title>相册架 · ComfyUI Album Shelf</title>
<link rel="manifest" href="./manifest.webmanifest">
<link rel="apple-touch-icon" href="./apple-touch-icon.png">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
<meta name="apple-mobile-web-app-title" content="相册架">
<meta name="theme-color" content="#f4f1ea">
<link rel="stylesheet" href="./style.css">
</head>
<body>'''

tail = '''
<script src="./app.js"></script>
<script>
if('serviceWorker' in navigator){
  window.addEventListener('load',()=>navigator.serviceWorker.register('./sw.js').catch(()=>{}));
}
</script>
</body>
</html>
'''

OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(head + body + tail, encoding="utf-8")
print("index.html lines", len((head + body + tail).splitlines()))
