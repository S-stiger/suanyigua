# 小严漂亮 · 后端服务

Spring Boot 2.7 服务：邮箱验证码注册登录（7 天有效）、Token 数据库持久化与启动恢复、算一卦历史持久化、老虎机积分记录。默认纯内存缓存，Redis 可拔插。分层参考本机 `xiaokeeditor/src/backend/developer-doc`（MyBatis-Plus + MySQL + 邮件验证码）。

## 技术基线

| 项目 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 1.8 | 本机已安装 Java 8 |
| Spring Boot | 2.7.18 | 兼容 Java 8 |
| 构建 | Maven Wrapper 3.9.6 | 自带 `mvnw` / `mvnw.cmd` |
| 持久层 | MyBatis-Plus 3.5.2 + MySQL | 五张表：`user` / `divination_record` / `laohuji` / `slot_config` / `points_code` |
| 数据库迁移 | Flyway 7.15.0 | 启动时执行 `db/migration/` 下的版本化 DDL；社区版 8+ 不支持 MySQL 5.7，故锁定 7.x 最后一版 |
| 端口 | 8080 | `xiaoyan-server/src/main/resources/application.yml` |

## 目录结构

```
backend/
├─ pom.xml                  父工程：聚合模块 + 公共版本（Java / 编码 / MyBatis-Plus）
├─ mvnw / mvnw.cmd / .mvn/  Maven Wrapper
└─ xiaoyan-server/        主服务模块
   ├─ pom.xml
   └─ src/                  main/java、main/resources、test/java
      └─ main/resources/db/migration/   Flyway 版本化 DDL（V1__init_schema.sql）
```

新增后端模块时：在 `backend/` 下建同名目录、写自己的 `pom.xml`（`parent` 指向父工程），并在根 `pom.xml` 的 `<modules>` 中登记。

## 初始化数据库

```sql
CREATE DATABASE IF NOT EXISTS xiaoyan
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

建库后**无需手动执行 DDL**：服务启动时由 Flyway 自动执行 `xiaoyan-server/src/main/resources/db/migration/V1__init_schema.sql`，并创建 `flyway_schema_history` 记录版本。测试使用 H2 内存库，通过 `spring.sql.init` 执行同一份 V1 脚本（Flyway 7 不识别 H2 2.x 的兼容模式，仅测试侧改用 SQL 初始化）。

已有旧库（表已手工建好、无 `flyway_schema_history`）由 `baseline-on-migrate: true` + `baseline-version: 1` 自动以 V1 建立基线，跳过初始建表；之后新增的 `V2__*.sql` 等迁移会正常执行。该策略假设旧库已具备当前五张表及 `user.token` 等字段；更旧的库需先手工补齐。后续改表只新增版本化脚本，**不要修改已执行的迁移文件**（`validate-on-migrate: true` 会校验校验和）。

## 配置

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `XIAOYAN_DB_URL` | `jdbc:mysql://localhost:3306/xiaoyan?...` | MySQL 地址 |
| `XIAOYAN_DB_USER` / `XIAOYAN_DB_PASSWORD` | `root` / `root` | 数据库账号 |
| `XIAOYAN_MAIL_HOST` | 空 | SMTP 主机；为空时进入开发模式 |
| `XIAOYAN_MAIL_PORT` / `_USER` / `_PASSWORD` | 465 / 空 / 空 | SMTP 配置 |
| `XIAOYAN_TOKEN_SECRET` | 开发默认值 | 生产必须替换 |
| `XIAOYAN_AUTH_DEV_MODE` | `true` | 生产设为 `false` |
| `XIAOYAN_CACHE_TYPE` | `memory` | `memory` 纯内存；`auto` 有 Redis 就用 Redis；`redis` 优先 Redis，失败回落内存 |
| `XIAOYAN_REDIS_HOST` / `_PORT` / `_PASSWORD` / `_PREFIX` | localhost / 6379 / 空 / `xiaoyan:` | Redis 可选配置 |

开发模式未配置 SMTP 时，验证码输出到后端日志，并随 `/api/auth/code` 的 `data.devCode` 返回；前端登录层会自动填入。

Token 写入 `user.token`，项目启动时自动加载到缓存；缓存未命中会回查数据库，因此重启或缓存丢失都不会立即掉登录。

## 运行

在 `backend/` 目录（父工程会聚合全部模块）：

```bash
./mvnw test                                  # Windows: mvnw.cmd test
./mvnw clean package                         # 同时产出 zip 交付包
./mvnw spring-boot:run -pl xiaoyan-server  # 启动主服务
```

`mvn clean package` 产物在 `xiaoyan-server/target/`：

- `xiaoyan-server.jar`：Spring Boot 瘦 jar（约 250 KB，仅本项目 class，用 `PropertiesLauncher` 从外部 `lib/` 加载依赖），单独 `java -jar` 时须保证同目录有 `lib/`。
- `xiaoyan-server-0.0.1-SNAPSHOT.zip`：参考 `developer-doc` 的 assembly 布局，解压后为 `xiaoyan-server/`，含 `bin/start.bat`（Windows）、`bin/start.sh`（Unix）、`config/application.yml`、`db/migration/V1__init_schema.sql`、`lib/*.jar`、`static/`（前端 H5）和瘦 jar。启动脚本切到解压根目录并以 `-Dloader.path=lib` 启动，Spring Boot 自动读取 `config/application.yml` 覆盖 jar 内配置。
- assembly 先生成展开目录，再由 PowerShell `Compress-Archive` 打成 zip，避免部分环境对 Java 写出 zip 的归档加密策略影响产物。

**前端构建与静态资源**：前端提供独立命令 `cd frontend && npm run build:backend`（先 `npm run build`，再由 `scripts/copy-dist.mjs` 把 `dist/*` 复制到 `backend/xiaoyan-server/src/main/resources/static/`）。后端 `mvn package` 在 `prepare-package` 阶段调用该命令，静态资源不进 jar，作为 zip 的 `static/` 单独输出；`application.yml` 配置 `spring.web.resources.static-locations: classpath:/static/,file:./static/,file:./src/main/resources/static/,file:./backend/xiaoyan-server/src/main/resources/static/`：zip 交付包从外部 `static/` 读取，IntelliJ 从模块根启动时从源码 `src/main/resources/static/` 读取，根路径 `/` 均返回 H5 首页 `index.html`，`/api/**` 仍为接口。只打后端包不构建前端时加 `-DskipFrontend=true`。

也可进入模块单独构建：`cd xiaoyan-server && ../mvnw spring-boot:run`。

> 本机 JDK 8u66 证书库过旧，`./mvnw` 首次下载可能报 PKIX 错误；可升级 JDK，或导入 Maven Central 根证书。仓库未改动任何 JDK 配置。

## 接口

统一响应 `{ "code": 0, "message": "ok", "data": ... }`；登录类接口之外的 `/api/**` 需 `Authorization: Bearer <token>`。

- `POST /api/auth/code` `{email}` → 发送验证码
- `POST /api/auth/login` `{email, code}` → 首次登录即注册，返回 7 天 token
- `GET /api/auth/me` → 当前用户
- `POST /api/auth/logout` → 退出并清除库与缓存中的 token
- `POST /api/divination/consume` → 起卦前原子扣 1 积分（不足返回 400）
- `POST /api/divination/records` → 静默备份起卦记录
- `GET /api/divination/records?limit=100` → 查询本人记录
- `GET /api/laohuji/account` → 当前账号积分（首次自动建行）
- `GET /api/laohuji/config` → 当前游戏配置（每局开始前前端先拉取）
- `POST /api/laohuji/spin` `{clientId, bets}` → 押注跑灯（服务端权威 + 幂等）
- `POST /api/laohuji/double` `{guess}` → 比倍猜大小
- `POST /api/laohuji/cashout` → 收手落袋
- `POST /api/laohuji/relief` → 领取每日救济金
- `PUT /api/laohuji/config`（管理员）→ 保存参数，写库并即时生效
- `POST /api/laohuji/config/reset`（管理员）→ 恢复默认参数
- `GET /api/health` → 健康检查

**管理员**：设置 `XIAOYAN_ADMIN_EMAILS=你的邮箱`，登录后菜单出现「生成兑换码」；进入老虎机后右上角「调参」可打开参数配置页，改动保存即生效。

完整字段与错误码见 `docs/backend/02-注册登录与数据表.md`。
