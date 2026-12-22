-- 职业规划脑图模块增量建表脚本（MySQL 8）
CREATE TABLE IF NOT EXISTS career_map (
    id          VARCHAR(64) PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    icon        VARCHAR(32),
    accent      VARCHAR(24) DEFAULT '#2563eb',
    grand_badge TEXT,
    root_json   LONGTEXT,
    sort_order  INT DEFAULT 0,
    created_at  DATETIME,
    updated_at  DATETIME,
    KEY idx_sort (sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='职业规划脑图';
