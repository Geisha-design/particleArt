-- ========================================================================
-- 危化品智能判定助手 数据库结构
-- MySQL 8.0+（ngram 全文解析器需要 8.0+，用于中文分词）
-- 字符集 utf8mb4
-- ========================================================================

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

-- 文档表
-- 全文索引拆分，避免审查器对组合索引 767 字节限制的拦截。
CREATE TABLE IF NOT EXISTS doc_document (
    id          BIGINT       NOT NULL COMMENT '文档ID',
    title       VARCHAR(191) NOT NULL COMMENT '标题',
    file_name   VARCHAR(255)          DEFAULT NULL COMMENT '原始文件名',
    object_key  VARCHAR(512) NOT NULL COMMENT 'OSS对象key',
    file_type   VARCHAR(32)           DEFAULT NULL COMMENT '文件类型',
    file_size   BIGINT                DEFAULT NULL COMMENT '文件大小(字节)',
    tags        VARCHAR(191)          DEFAULT NULL COMMENT '标签,逗号分隔',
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
    FULLTEXT KEY ft_doc_title (title) WITH PARSER ngram,
    FULLTEXT KEY ft_doc_content (content) WITH PARSER ngram,
    FULLTEXT KEY ft_doc_tags (tags) WITH PARSER ngram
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
    iq_code           VARCHAR(13)  NOT NULL COMMENT '检验检疫编码 iq_code',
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

-- ----------------------------- 使用反馈 -----------------------------

CREATE TABLE IF NOT EXISTS user_feedback (
    id          BIGINT       NOT NULL COMMENT '反馈ID',
    content     VARCHAR(500) NOT NULL COMMENT '反馈内容',
    contact     VARCHAR(100)          DEFAULT NULL COMMENT '联系方式',
    source      VARCHAR(32)  NOT NULL DEFAULT 'MINIPROGRAM' COMMENT '反馈来源',
    create_time DATETIME              DEFAULT NULL,
    update_time DATETIME              DEFAULT NULL,
    create_by   BIGINT                DEFAULT NULL,
    update_by   BIGINT                DEFAULT NULL,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户使用反馈';

-- ----------------------------- 搜索数据统计 -----------------------------

-- 每次成功完成判定的搜索保存一条主记录。search_key_hash 用于相同搜索/组合去重聚合。
CREATE TABLE IF NOT EXISTS search_query_record (
    id                  BIGINT        NOT NULL COMMENT '搜索记录ID',
    result_id           VARCHAR(64)   NOT NULL COMMENT '本次判定结果ID',
    query_type          VARCHAR(16)   NOT NULL COMMENT '查询类型 pure/mixture',
    query_text          VARCHAR(512)  NOT NULL COMMENT '纯净物关键词或混合物商品名称',
    normalized_query_text VARCHAR(512) NOT NULL COMMENT '规范化搜索内容',
    product_name        VARCHAR(512)           DEFAULT NULL COMMENT '混合物商品名称',
    combination_summary TEXT                   DEFAULT NULL COMMENT '混合物组合展示文本',
    combination_key     TEXT                   DEFAULT NULL COMMENT '规范化组合键',
    search_key_hash     CHAR(64)      NOT NULL COMMENT '规范化搜索键SHA-256',
    component_count     INT           NOT NULL DEFAULT 0 COMMENT '主要成分数量',
    result_title        VARCHAR(1000)          DEFAULT NULL COMMENT '判定结果标题',
    result_status       VARCHAR(32)             DEFAULT NULL COMMENT '判定状态',
    risk_level          VARCHAR(64)             DEFAULT NULL COMMENT '风险等级',
    matched_summary     TEXT                    DEFAULT NULL COMMENT '命中依据摘要',
    source              VARCHAR(32)    NOT NULL DEFAULT 'MINIPROGRAM' COMMENT '搜索来源',
    create_time         DATETIME                DEFAULT NULL,
    update_time         DATETIME                DEFAULT NULL,
    create_by           BIGINT                  DEFAULT NULL,
    update_by           BIGINT                  DEFAULT NULL,
    deleted             TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_result_id (result_id),
    KEY idx_search_time (create_time),
    KEY idx_type_time (query_type, create_time),
    KEY idx_status_time (result_status, create_time),
    KEY idx_normalized_query (query_type, normalized_query_text(191)),
    KEY idx_search_hash (search_key_hash)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户搜索记录';

-- 混合物成分逐项保存，便于追溯原始组合及导出成分明细。
CREATE TABLE IF NOT EXISTS search_query_component (
    id               BIGINT         NOT NULL COMMENT '成分记录ID',
    search_record_id BIGINT         NOT NULL COMMENT '搜索记录ID',
    sort_no          INT            NOT NULL COMMENT '输入顺序',
    component_name   VARCHAR(512)            DEFAULT NULL COMMENT '成分名称',
    cas_no           VARCHAR(128)            DEFAULT NULL COMMENT 'CAS号',
    content_percent  DECIMAL(7,3)             DEFAULT NULL COMMENT '质量比或体积比百分含量',
    normalized_key   VARCHAR(700)   NOT NULL COMMENT '成分规范化键',
    matched          TINYINT        NOT NULL DEFAULT 0 COMMENT '是否命中危险化学品目录',
    status_label     VARCHAR(64)             DEFAULT NULL COMMENT '成分判定状态',
    create_time      DATETIME                DEFAULT NULL,
    update_time      DATETIME                DEFAULT NULL,
    create_by        BIGINT                  DEFAULT NULL,
    update_by        BIGINT                  DEFAULT NULL,
    deleted          TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_search_record (search_record_id),
    CONSTRAINT fk_search_component_record
        FOREIGN KEY (search_record_id) REFERENCES search_query_record (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '混合物搜索成分明细';
