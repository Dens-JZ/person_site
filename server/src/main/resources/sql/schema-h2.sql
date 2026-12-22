-- ============ H2（MySQL 兼容模式）建表脚本：开发环境自动执行 ============
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    VARCHAR(80)  NOT NULL,
    nickname    VARCHAR(50),
    created_at  TIMESTAMP
);

CREATE TABLE IF NOT EXISTS article (
    id           VARCHAR(32) PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    summary      VARCHAR(1000),
    content      CLOB,
    category     VARCHAR(50),
    tags         TEXT,
    cover        VARCHAR(500),
    view_count   INT DEFAULT 0,
    status       VARCHAR(20) DEFAULT 'published',
    pinned       INT DEFAULT 0,
    publish_date DATE,
    is_deleted   INT DEFAULT 0,
    created_at   TIMESTAMP,
    updated_at   TIMESTAMP
);

CREATE TABLE IF NOT EXISTS project (
    id              VARCHAR(32) PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    category        VARCHAR(50),
    period          VARCHAR(50),
    role            VARCHAR(100),
    company         VARCHAR(100),
    summary         VARCHAR(2000),
    description     CLOB,
    content         CLOB,
    cover           VARCHAR(500),
    highlights      TEXT,
    responsibilities TEXT,
    tech_stack      TEXT,
    featured        INT DEFAULT 0,
    sort_order      INT DEFAULT 0,
    is_deleted      INT DEFAULT 0,
    created_at      TIMESTAMP,
    updated_at      TIMESTAMP
);

CREATE TABLE IF NOT EXISTS skill_icon (
    id         VARCHAR(64) PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    icon       VARCHAR(500) NOT NULL,
    sort_order INT DEFAULT 0,
    enabled    INT DEFAULT 1,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS honor (
    id          VARCHAR(32) PRIMARY KEY,
    title       VARCHAR(200) NOT NULL,
    level       VARCHAR(20),
    date_label  VARCHAR(50),
    description VARCHAR(2000),
    sort_order  INT DEFAULT 0,
    created_at  TIMESTAMP
);

CREATE TABLE IF NOT EXISTS education (
    id         VARCHAR(32) PRIMARY KEY,
    school     VARCHAR(100) NOT NULL,
    degree     VARCHAR(20),
    major      VARCHAR(100),
    period     VARCHAR(50),
    note       VARCHAR(2000),
    sort_order INT DEFAULT 0,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS work_experience (
    id          VARCHAR(32) PRIMARY KEY,
    company     VARCHAR(100) NOT NULL,
    role        VARCHAR(100),
    period      VARCHAR(50),
    description VARCHAR(2000),
    sort_order  INT DEFAULT 0,
    created_at  TIMESTAMP
);

CREATE TABLE IF NOT EXISTS skill (
    id         VARCHAR(32) PRIMARY KEY,
    group_name VARCHAR(50) NOT NULL,
    item       VARCHAR(100) NOT NULL,
    sort_order INT DEFAULT 0,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS site_config (
    config_key   VARCHAR(50) PRIMARY KEY,
    config_value TEXT,
    updated_at   TIMESTAMP
);

CREATE TABLE IF NOT EXISTS upload_file (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    filename      VARCHAR(200),
    original_name VARCHAR(300),
    path          VARCHAR(400),
    size          BIGINT DEFAULT 0,
    mime          VARCHAR(100),
    created_at    TIMESTAMP
);

CREATE TABLE IF NOT EXISTS career_map (
    id          VARCHAR(64) PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    icon        VARCHAR(32),
    accent      VARCHAR(24) DEFAULT '#2563eb',
    grand_badge TEXT,
    root_json   CLOB,
    sort_order  INT DEFAULT 0,
    created_at  TIMESTAMP,
    updated_at  TIMESTAMP
);
