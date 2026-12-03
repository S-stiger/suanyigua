-- V2：用户表增加名称字段，注册时填写，积分排行榜展示
-- 老账号该字段为 NULL，排行榜会回退显示脱敏邮箱
ALTER TABLE `user` ADD COLUMN `name` VARCHAR(32) DEFAULT NULL;
