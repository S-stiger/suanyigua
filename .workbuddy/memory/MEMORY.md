# 小严漂亮 · 项目长期记忆

## 项目定位
- 用户明确：本项目是个人**研究学习**用途，不考虑法律与监管。文档里不写合规/法务/监管/博彩红线内容，此前相关表述已清理；只保留"研究学习用途"定位与用户明确要的产品行为（如算一卦不预测生男生女）。
- 技术栈：前端 Vue 3 + Vite + TS（H5，390px 单屏，宣纸/墨色/朱砂）；后端 Java Spring Boot 2.7 + MyBatis-Plus + MySQL，H2 测试；邮箱验证码登录 7 天，token 存库+缓存；缓存抽象 CacheStore（内存默认，Redis 可拔插）。
- 目录：frontend/、backend/、docs/。后端是 Maven 多模块：`backend/pom.xml` 为父聚合工程（packaging=pom），现有服务在 `backend/xiaoyan-server/`，SQL 升级脚本在根 `backend/sql/`；新增后端模块时并列建目录并在根 pom 的 modules 登记。两端均按功能域组织：前端 `src/app`（启动/状态/菜单）、`src/shared`（跨功能复用）、`src/divination`、`src/slot`；后端 `com.xiaoyan.feature.{auth,divination,slot}` + `common/` + `infra/`。新增功能不得散落在全局 pages/domain/cache 等目录。

## 算一卦（已上线）
- 六爻铜钱起卦：字=2/背=3，6 老阴动/7 少阳/8 少阴/9 老阳动，概率 1/8、3/8、3/8、1/8；六爻自下而上；动爻翻转得变卦。
- 解读用 `questionFocus.ts` 按问题归类切视角（问事视角），不做吉凶断言；敏感问题（生男生女/疾病/号码）给边界说明并转安全视角。
- 起卦动画：点击翻面、长按蓄力（影响时长不影响频率，摇壳 CSS 固定 0.4s）、铜钱入壳、散钱停留、克隆飞行到对应爻、六爻归书过渡；收集时原件即时隐藏防残影。
- 全局：禁框选/长按菜单/拖拽；除解卦页外所有页面单屏不滚动；隐藏滚动条；顶部标题居中、返回仅图标；localStorage 存历史并静默 POST 备份。

## 老虎机（设计定稿 v2.0，已完成）
- **玩法形态（用户三次澄清后定稿）**：经典街机跑灯式水果机，不是三轴转轴。24 格灯盘 + 8 门押注 + 跑灯停格 + 倍率灯 + 特殊奖 + 比倍猜大小。v1.x 三轴版作废。
- 积分：押注式（可输可赢），注册时即建账户并赠送默认 **20**（旧库未改过的 1000 启动时一次性迁移），救济金每日一次 500；积分主数据在 laohuji 表。管理员可生成带积分的**秘钥**（`points_code` 表），用户兑换一次性到账。
- 符号/赔率、灯盘序列、特殊奖概率、送灯、比倍的完整数值见 `docs/frontend/features/slot-machine/02-玩法与数值设计.md`（研究用可配合集中的服务端常量调参）。
- 结果权威在服务端：停格/赔率/特殊奖/比倍数字都由服务端定，前端只播放动画；POST spin 带 clientId 幂等键防重复扣分。
- 待开发组件：SlotMachinePage / ReelBoard / BetPanel / DoublePanel / SymbolIcon / domain/slotMachine.ts；后端接口 GET account + POST spin/double/cashout/relief。
- 状态：2026-12-02 **前后端已完成并验证通过**。交互原型在 `docs/prototypes/slot-machine-prototype.html`（正方形灯盘/大小水果/幸运格6特殊奖/比倍/9段真实音效，保留未动）。
- 后端：`com.xiaoyan.feature.slot` 功能域（config/engine/dto/account/points），`slot_config` 单行 JSON 参数表；服务端权威 + clientId 幂等 + 原子扣分；比倍 number 与判定同源。管理员白名单 `XIAOYAN_ADMIN_EMAILS` → role=ADMIN，PUT config/reset 仅管理员可写。
- 前端：`src/slot/`（engine/slotGame.js 工厂引擎 + slotAudio/slotIcons、api/slotApi.ts、styles/slot.css）+ `pages/SlotMachinePage.vue` + `AdminConfigPage.vue`。每局 spin 前先 GET config（管理员改动即时生效）。
- 用户口径：说"概览参数"=游戏全部可调数值。管理员改参数要持久化 DB、改完立刻生效。
- 积分秘钥：`points_code` 表 + `com.xiaoyan.feature.slot.points` 包；生成 `SYG-XXXX-XXXX-XXXX`，生成/列表仅 ADMIN，兑换任意登录用户；条件更新 `used_by IS NULL` + 原子加分保证一次兑换。前端 `src/slot/pages/PointsPage.vue` 兑换、`AdminConfigPage.vue` 生成/复制、`src/shared/utils/clipboard.ts` 复制回退；文档 `04-积分秘钥.md`。
- 验证：后端 mvn test 12 项全绿；前端 npm test 45/45 + npm run build 通过。本地 Maven 命令见当日工作日志（JDK8u66+指定 repo）。
