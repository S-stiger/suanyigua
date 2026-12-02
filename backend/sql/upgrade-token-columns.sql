-- 已有数据库升级：为 user 表增加 token 持久化字段（三张表不变）
ALTER TABLE `user`
  ADD COLUMN `token` VARCHAR(512) DEFAULT NULL COMMENT '当前有效登录令牌，项目启动时载入缓存' AFTER `last_login_at`,
  ADD COLUMN `token_expire_at` DATETIME DEFAULT NULL COMMENT '令牌过期时间' AFTER `token`;

-- 可选：清理历史失效 token
-- UPDATE `user` SET `token` = NULL, `token_expire_at` = NULL WHERE `token_expire_at` < NOW();
