@echo off
chcp 65001 >nul
title 相册架 · ComfyUI Album Shelf
cd /d "%~dp0"

echo ============================================
echo   相册架 · ComfyUI Album Shelf
echo ============================================
echo.

set PY=
where python >nul 2>nul && set PY=python
if "%PY%"=="" (where py >nul 2>nul && set PY=py)
if "%PY%"=="" (
  echo [错误] 没找到 Python。请先安装 Python 3，或取消本窗口。
  pause
  exit /b 1
)

echo [1/2] 本机地址:   http://127.0.0.1:8080
echo [2/2] 局域网地址:  在 iPad 上把 127.0.0.1 换成下面任一 IP
echo.
ipconfig | findstr /r "IPv4"
echo.
echo 用法：
echo   - PC 浏览器打开 http://127.0.0.1:8080
echo   - iPad 浏览器打开 http://上面某个IP:8080
echo   - iPad 分享菜单 -^> 添加到主屏幕，即可全屏使用
echo.
echo 按 Ctrl+C 停止服务。首次打开会加载全部相册，请稍候。
echo ============================================
echo.

%PY% -m http.server 8080 --bind 0.0.0.0
pause
