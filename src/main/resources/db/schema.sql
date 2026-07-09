-- ========================================================================
-- OSS 文档搜索系统 数据库结构
-- MySQL 8.0+（ngram 全文解析器需要 8.0+，用于中文分词）
-- 字符集 utf8mb4
-- ========================================================================

CREATE DATABASE IF NOT EXISTS particle_search
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE particle_search;

-- ----------------------------- 文档 -----------------------------

-- 文档分类
CREATE TABLE IF NOT EXISTS doc_category (
    id          BIGINT      NOT NULL,
    parent_id   BIGINT      NOT NULL DEFAULT 0,
    name        VARCHAR(64) NOT NULL COMMENT '分类名称',
    sort        INT         NOT NULL DEFAULT 0,
    create_time DATETIME             DEFAULT NULL,
    update_time DATETIME             DEFAULT NULL,
    create_by   BIGINT               DEFAULT NULL,
    update_by   BIGINT               DEFAULT NULL,
    deleted     TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文档分类';

-- 文档表（核心：title/content/tags 建立 ngram 全文索引）
CREATE TABLE IF NOT EXISTS doc_document (
    id          BIGINT       NOT NULL COMMENT '文档ID',
    title       VARCHAR(255) NOT NULL COMMENT '标题',
    file_name   VARCHAR(255)          DEFAULT NULL COMMENT '原始文件名',
    object_key  VARCHAR(512) NOT NULL COMMENT 'OSS对象key',
    file_type   VARCHAR(32)           DEFAULT NULL COMMENT '文件类型',
    file_size   BIGINT                DEFAULT NULL COMMENT '文件大小(字节)',
    tags        VARCHAR(512)          DEFAULT NULL COMMENT '标签,逗号分隔',
    category_id BIGINT                DEFAULT NULL COMMENT '分类ID',
    content     MEDIUMTEXT            DEFAULT NULL COMMENT '正文(Tika提取,用于全文索引)',
    summary     VARCHAR(500)          DEFAULT NULL COMMENT '摘要',
    owner_id    BIGINT                DEFAULT NULL COMMENT '上传者ID',
    create_time DATETIME              DEFAULT NULL,
    update_time DATETIME              DEFAULT NULL,
    create_by   BIGINT                DEFAULT NULL,
    update_by   BIGINT                DEFAULT NULL,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_file_type (file_type),
    KEY idx_category (category_id),
    -- ngram 解析器支持中文分词，MySQL 8.0+；可在 my.cnf 设 ngram_token_size=2
    FULLTEXT KEY ft_doc (title, content, tags) WITH PARSER ngram
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文档';
