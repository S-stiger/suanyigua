@echo off
rem 小严漂亮后端启动脚本：切到 zip 根目录，外部 lib/ 加载依赖，config/ 与 static/ 均从根目录读取
cd /d "%~dp0.."
java -Dloader.path=lib -jar xiaoyan-server.jar %*
pause
