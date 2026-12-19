-- =====================================================================
-- 增量升级脚本（2026-10）：项目 Markdown 化 + 技能图标滚动流 + Logo/头像图片化
-- 适用：已按旧版 schema-mysql.sql 初始化过的生产库，执行一次即可
-- 执行方式：mysql -u root -p person_site < upgrade-2026-10-project-md.sql
-- =====================================================================
USE person_site;

-- 1) 项目表：新增 Markdown 正文与封面图字段
ALTER TABLE project ADD COLUMN content LONGTEXT NULL AFTER description;
ALTER TABLE project ADD COLUMN cover VARCHAR(500) NULL AFTER content;

-- 2) 技能图标表（前台技术栈滚动流，后台可配置）
CREATE TABLE IF NOT EXISTS skill_icon (
    id         VARCHAR(64) PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    icon       VARCHAR(500) NOT NULL,
    sort_order INT DEFAULT 0,
    enabled    TINYINT DEFAULT 1,
    created_at DATETIME
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='技能图标';

-- 3) 站点配置：Logo 图片 / 个人头像 / 公安备案号 / 联系电话 / 扫码二维码（KV 表无需加列，写入初始值便于后台识别）
INSERT IGNORE INTO site_config (config_key, config_value, updated_at) VALUES ('logo_image', '', NOW());
INSERT IGNORE INTO site_config (config_key, config_value, updated_at) VALUES ('avatar_image', '', NOW());
INSERT IGNORE INTO site_config (config_key, config_value, updated_at) VALUES ('beian_police', '湘公网安备43130202000374号', NOW());
INSERT IGNORE INTO site_config (config_key, config_value, updated_at) VALUES ('contact_phone', '', NOW());
INSERT IGNORE INTO site_config (config_key, config_value, updated_at) VALUES ('qr_wechat', '', NOW());
INSERT IGNORE INTO site_config (config_key, config_value, updated_at) VALUES ('qr_douyin', '', NOW());
INSERT IGNORE INTO site_config (config_key, config_value, updated_at) VALUES ('qr_xiaohongshu', '', NOW());

-- 说明：历史项目的 Markdown 正文由后端启动时自动迁移（ProjectContentMigrator），
-- 会将 description / responsibilities / highlights 拼接为 content，无需手动处理。
