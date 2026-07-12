-- ========================================================================
-- 危化品智能判定助手 数据库结构
-- MySQL 8.0+（ngram 全文解析器需要 8.0+，用于中文分词）
-- 字符集 utf8mb4
-- ========================================================================

CREATE DATABASE IF NOT EXISTS hazchem_assistant
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE hazchem_assistant;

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

-- ----------------------------- 危化品判定基础数据 -----------------------------

-- 危险化学品目录（2015版，含后续公告新增条目）
-- 数据可由仓库根目录 base_hazardous_chemical_catalog*.sql 导入。
CREATE TABLE IF NOT EXISTS base_hazardous_chemical_catalog (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    serial_no      INT UNSIGNED    NOT NULL COMMENT '目录序号（非唯一）',
    chemical_name  VARCHAR(512)    NOT NULL COMMENT '品名',
    chemical_alias VARCHAR(512)             DEFAULT NULL COMMENT '别名',
    cas_no         VARCHAR(128)             DEFAULT NULL COMMENT 'CAS号',
    hscode         VARCHAR(32)              DEFAULT NULL COMMENT 'HS编码',
    remark         VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (id),
    KEY idx_serial_no (serial_no),
    KEY idx_cas_no (cas_no),
    KEY idx_hscode (hscode),
    KEY idx_chemical_name (chemical_name(191))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '危险化学品目录基础数据';

-- 历年进口报关单危险化学品样例
-- 数据可由 outputs/import_dangerous_chemicals_base.sql 中同名表数据导入。
CREATE TABLE IF NOT EXISTS import_dangerous_chemical_samples (
    id                INT UNSIGNED NOT NULL COMMENT '编号',
    code_ts           CHAR(10)     NOT NULL COMMENT '商品编码 code_ts',
    iq_code           CHAR(13)     NOT NULL COMMENT '检验检疫编码 iq_code',
    g_name            VARCHAR(80)  NOT NULL COMMENT '商品名称 g_name',
    g_model           VARCHAR(255) NOT NULL COMMENT '规格型号/申报要素 g_model',
    product_char_code VARCHAR(20)  NOT NULL COMMENT '产品特征代码 product_char_code',
    ung_g_name        VARCHAR(20)           DEFAULT NULL COMMENT '危险类别/UN分类 ung_g_name',
    PRIMARY KEY (id),
    KEY idx_code_ts (code_ts),
    KEY idx_iq_code (iq_code),
    KEY idx_g_name (g_name),
    KEY idx_product_char_code (product_char_code),
    KEY idx_ung_g_name (ung_g_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '进口危险化学品样例基础数据';
