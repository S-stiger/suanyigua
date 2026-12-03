// 将前端构建产物复制到后端静态资源目录，供后端打包时作为独立 static/ 输出到 zip。
// 用法：npm run build:backend（内部先 build，再执行本脚本）；也可单独 node scripts/copy-dist.mjs。
import { cpSync, existsSync, mkdirSync, rmSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const frontendRoot = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const distDir = resolve(frontendRoot, 'dist');
const targetDir = resolve(
  frontendRoot,
  '../backend/xiaoyan-server/src/main/resources/static'
);

if (!existsSync(distDir)) {
  throw new Error(`未找到前端构建产物：${distDir}，请先执行 npm run build`);
}

rmSync(targetDir, { recursive: true, force: true });
mkdirSync(targetDir, { recursive: true });
cpSync(distDir, targetDir, { recursive: true });

console.log(`前端产物已写入：${targetDir}`);
