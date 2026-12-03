-- Flyway V1：小严漂亮初始表结构（user / divination_record / laohuji / slot_config / points_code）
-- 新库由 Flyway 自动执行；已有旧库通过 baseline-on-migrate=true, baseline-version=1 跳过本版本。
-- MySQL 8 可直接执行；建库：CREATE DATABASE IF NOT EXISTS xiaoyan DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `email` VARCHAR(128) NOT NULL COMMENT '登录邮箱，唯一',
  `ip` VARCHAR(64) DEFAULT NULL COMMENT '最近一次登录 IP',
  `password` VARCHAR(128) DEFAULT NULL COMMENT '预留：后续密码登录',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  `role` VARCHAR(16) NOT NULL DEFAULT 'USER' COMMENT 'USER 普通用户 ADMIN 管理员',
  `last_login_at` DATETIME DEFAULT NULL,
  `token` VARCHAR(512) DEFAULT NULL COMMENT '当前有效登录令牌，项目启动时载入缓存',
  `token_expire_at` DATETIME DEFAULT NULL COMMENT '令牌过期时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_email` (`email`)
);

CREATE TABLE IF NOT EXISTS `divination_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '关联 user.id',
  `question` VARCHAR(500) NOT NULL COMMENT '起卦时所问问题',
  `cast_json` VARCHAR(128) NOT NULL COMMENT '六爻结果 JSON，索引 0 为初爻',
  `holds_json` VARCHAR(1024) DEFAULT NULL COMMENT '六次蓄力毫秒与时间戳 JSON',
  `ben` VARCHAR(32) DEFAULT NULL COMMENT '本卦',
  `bian` VARCHAR(32) DEFAULT NULL COMMENT '变卦',
  `client_time` VARCHAR(32) DEFAULT NULL COMMENT '前端记录时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_syg_user_time` (`user_id`, `created_at`)
);

CREATE TABLE IF NOT EXISTS `laohuji` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '关联 user.id，一个账号一条',
  `points` INT NOT NULL DEFAULT 0 COMMENT '老虎机积分（首版仅记录，不涉及真钱）',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_laohuji_user` (`user_id`)
);

-- 老虎机可调参数：单行 JSON 配置，管理员修改后即时生效（服务端缓存失效 + 每局读取）
CREATE TABLE IF NOT EXISTS `slot_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(64) NOT NULL DEFAULT 'default' COMMENT '配置名，当前固定 default',
  `config_json` TEXT NOT NULL COMMENT '完整玩法参数 JSON（灯盘/赔率/特殊奖/送灯/比倍/经济）',
  `version` INT NOT NULL DEFAULT 1 COMMENT '每次保存自增，便于前端识别配置变更',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人 user.id',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_slot_config_name` (`name`)
);

-- 积分秘钥：管理员生成并复制给普通用户，每个秘钥只能兑换一次
CREATE TABLE IF NOT EXISTS `points_code` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL COMMENT '秘钥，唯一，形如 SYG-XXXX-XXXX-XXXX',
  `points` INT NOT NULL COMMENT '秘钥内含积分',
  `created_by` BIGINT NOT NULL COMMENT '生成人 user.id',
  `used_by` BIGINT DEFAULT NULL COMMENT '兑换人 user.id，NULL 表示未使用',
  `used_at` DATETIME DEFAULT NULL COMMENT '兑换时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_points_code` (`code`),
  KEY `idx_points_code_creator` (`created_by`, `created_at`)
);
