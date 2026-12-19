-- =====================================================================
-- 2026-11 博客升级：文章置顶
-- 适用：已有数据的 MySQL 生产库（新库直接执行 schema-mysql.sql 即可）
-- 执行：mysql -u root -p person_site < upgrade-2026-11-blog-footer.sql
-- =====================================================================

ALTER TABLE article
    ADD COLUMN pinned TINYINT NOT NULL DEFAULT 0 COMMENT '是否置顶：0否 1是' AFTER status;

-- 老文章没有更新时间时，用发布日期补齐；后续编辑会由后端自动写入真实更新时间
UPDATE article SET updated_at = publish_date WHERE updated_at IS NULL;

-- 页脚链接使用 site_config 的 JSON 键 footer_links，无需新增表。
