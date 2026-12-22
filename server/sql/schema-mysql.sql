-- =====================================================================
-- MySQL 8 建表脚本（生产环境使用）：docker-compose 初始化或手动执行均可
-- 执行方式：mysql -u root -p person_site < schema-mysql.sql
-- =====================================================================
CREATE DATABASE IF NOT EXISTS person_site DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE person_site;

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    VARCHAR(80)  NOT NULL,
    nickname    VARCHAR(50),
    created_at  DATETIME,
    KEY idx_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='管理员用户';

CREATE TABLE IF NOT EXISTS article (
    id           VARCHAR(32) PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    summary      VARCHAR(1000),
    content      LONGTEXT,
    category     VARCHAR(50),
    tags         TEXT,
    cover        VARCHAR(500),
    view_count   INT DEFAULT 0,
    status       VARCHAR(20) DEFAULT 'published',
    pinned       TINYINT DEFAULT 0,
    publish_date DATE,
    is_deleted   INT DEFAULT 0,
    created_at   DATETIME,
    updated_at   DATETIME,
    KEY idx_publish (publish_date DESC),
    KEY idx_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='技术文章';

CREATE TABLE IF NOT EXISTS project (
    id              VARCHAR(32) PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    category        VARCHAR(50),
    period          VARCHAR(50),
    role            VARCHAR(100),
    company         VARCHAR(100),
    summary         VARCHAR(2000),
    description     LONGTEXT,
    content         LONGTEXT,
    cover           VARCHAR(500),
    highlights      TEXT,
    responsibilities TEXT,
    tech_stack      TEXT,
    featured        TINYINT DEFAULT 0,
    sort_order      INT DEFAULT 0,
    is_deleted      INT DEFAULT 0,
    created_at      DATETIME,
    updated_at      DATETIME,
    KEY idx_sort (sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='过往项目';

CREATE TABLE IF NOT EXISTS skill_icon (
    id         VARCHAR(64) PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    icon       VARCHAR(500) NOT NULL,
    sort_order INT DEFAULT 0,
    enabled    TINYINT DEFAULT 1,
    created_at DATETIME
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='技能图标';

CREATE TABLE IF NOT EXISTS honor (
    id          VARCHAR(32) PRIMARY KEY,
    title       VARCHAR(200) NOT NULL,
    level       VARCHAR(20),
    date_label  VARCHAR(50),
    description VARCHAR(2000),
    sort_order  INT DEFAULT 0,
    created_at  DATETIME,
    KEY idx_sort (sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='荣誉';

CREATE TABLE IF NOT EXISTS education (
    id         VARCHAR(32) PRIMARY KEY,
    school     VARCHAR(100) NOT NULL,
    degree     VARCHAR(20),
    major      VARCHAR(100),
    period     VARCHAR(50),
    note       VARCHAR(2000),
    sort_order INT DEFAULT 0,
    created_at DATETIME,
    KEY idx_sort (sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='教育经历';

CREATE TABLE IF NOT EXISTS work_experience (
    id          VARCHAR(32) PRIMARY KEY,
    company     VARCHAR(100) NOT NULL,
    role        VARCHAR(100),
    period      VARCHAR(50),
    description VARCHAR(2000),
    sort_order  INT DEFAULT 0,
    created_at  DATETIME,
    KEY idx_sort (sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='工作经历';

CREATE TABLE IF NOT EXISTS skill (
    id         VARCHAR(32) PRIMARY KEY,
    group_name VARCHAR(50) NOT NULL,
    item       VARCHAR(100) NOT NULL,
    sort_order INT DEFAULT 0,
    created_at DATETIME,
    KEY idx_group (group_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='技能';

CREATE TABLE IF NOT EXISTS site_config (
    config_key   VARCHAR(50) PRIMARY KEY,
    config_value TEXT,
    updated_at   DATETIME
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='站点配置';

CREATE TABLE IF NOT EXISTS upload_file (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    filename      VARCHAR(200),
    original_name VARCHAR(300),
    path          VARCHAR(400),
    size          BIGINT DEFAULT 0,
    mime          VARCHAR(100),
    created_at    DATETIME
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='上传文件';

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
