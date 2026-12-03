#!/usr/bin/env bash
set -e
# 切到 zip 根目录，外部 lib/ 加载依赖，config/ 与 static/ 均从根目录读取
cd "$(dirname "$0")/.."
exec java -Dloader.path=lib -jar xiaoyan-server.jar "$@"
