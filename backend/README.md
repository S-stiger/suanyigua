# 小严漂亮 · 后端服务

Spring Boot 2.7 服务：邮箱验证码注册登录（7 天有效）、Token 数据库持久化与启动恢复、算一卦历史持久化、老虎机积分记录。默认纯内存缓存，Redis 可拔插。分层参考本机 `xiaokeeditor/src/backend/developer-doc`（MyBatis-Plus + MySQL + 邮件验证码）。

## 技术基线

| 项目 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 1.8 | 本机已安装 Java 8 |
| Spring Boot | 2.7.18 | 兼容 Java 8 |
| 构建 | Maven Wrapper 3.9.6 | 自带 `mvnw` / `mvnw.cmd` |
| 持久层 | MyBatis-Plus 3.5.2 + MySQL | 三张表：`user` / `divination_record` / `laohuji` |
| 端口 | 8080 | `xiaoyan-server/src/main/resources/application.yml` |

## 目录结构

```
backend/
├─ pom.xml                  父工程：聚合模块 + 公共版本（Java / 编码 / MyBatis-Plus）
├─ mvnw / mvnw.cmd / .mvn/  Maven Wrapper
├─ sql/                     跨模块共用数据库升级脚本
└─ xiaoyan-server/        主服务模块
   ├─ pom.xml
   └─ src/                  main/java、main/resources、test/java
```

新增后端模块时：在 `backend/` 下建同名目录、写自己的 `pom.xml`（`parent` 指向父工程），并在根 `pom.xml` 的 `<modules>` 中登记。

## 初始化数据库

```sql
CREATE DATABASE IF NOT EXISTS xiaoyan
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

表结构见 `xiaoyan-server/src/main/resources/schema.sql`。首次运行前执行该脚本；测试使用 H2 内存库自动建表，无需 MySQL。

已有旧库执行 `sql/upgrade-token-columns.sql` 为 `user` 表增加 `token` / `token_expire_at` 两列；表数量仍为三张。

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
./mvnw clean package
./mvnw spring-boot:run -pl xiaoyan-server  # 启动主服务
```

也可进入模块单独构建：`cd xiaoyan-server && ../mvnw spring-boot:run`。

> 本机 JDK 8u66 证书库过旧，`./mvnw` 首次下载可能报 PKIX 错误；可升级 JDK，或导入 Maven Central 根证书。仓库未改动任何 JDK 配置。

## 接口

统一响应 `{ "code": 0, "message": "ok", "data": ... }`；登录类接口之外的 `/api/**` 需 `Authorization: Bearer <token>`。

- `POST /api/auth/code` `{email}` → 发送验证码
- `POST /api/auth/login` `{email, code}` → 首次登录即注册，返回 7 天 token
- `GET /api/auth/me` → 当前用户
- `POST /api/auth/logout` → 退出并清除库与缓存中的 token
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

**管理员**：设置 `XIAOYAN_ADMIN_EMAILS=你的邮箱`，登录后菜单出现「参数配置」，改动保存即生效。

完整字段与错误码见 `docs/backend/02-注册登录与数据表.md`。
