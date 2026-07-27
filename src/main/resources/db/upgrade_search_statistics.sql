-- ========================================================================
-- 已有危化品助手数据库升级：搜索数据采集与统计
-- 适用版本：MySQL 8.0+
-- 执行说明：新库直接执行 schema.sql；已有库执行本文件即可。
-- ========================================================================

-- 每次成功完成判定的搜索保存一条主记录。
-- search_key_hash 用于将规范化后的相同搜索内容/组合聚合统计。
CREATE TABLE IF NOT EXISTS search_query_record (
    id                    BIGINT        NOT NULL COMMENT '搜索记录ID',
    result_id             VARCHAR(64)   NOT NULL COMMENT '本次判定结果ID',
    query_type            VARCHAR(16)   NOT NULL COMMENT '查询类型 pure/mixture',
    query_text            VARCHAR(512)  NOT NULL COMMENT '纯净物关键词或混合物商品名称',
    normalized_query_text VARCHAR(512)  NOT NULL COMMENT '规范化搜索内容',
    product_name          VARCHAR(512)           DEFAULT NULL COMMENT '混合物商品名称',
    combination_summary   TEXT                   DEFAULT NULL COMMENT '混合物组合展示文本',
    combination_key       TEXT                   DEFAULT NULL COMMENT '规范化组合键',
    search_key_hash       CHAR(64)      NOT NULL COMMENT '规范化搜索键SHA-256',
    component_count       INT           NOT NULL DEFAULT 0 COMMENT '主要成分数量',
    result_title          VARCHAR(1000)          DEFAULT NULL COMMENT '判定结果标题',
    result_status         VARCHAR(32)             DEFAULT NULL COMMENT '判定状态',
    risk_level            VARCHAR(64)             DEFAULT NULL COMMENT '风险等级',
    matched_summary       TEXT                    DEFAULT NULL COMMENT '命中依据摘要',
    source                VARCHAR(32)    NOT NULL DEFAULT 'MINIPROGRAM' COMMENT '搜索来源',
    create_time           DATETIME                DEFAULT NULL,
    update_time           DATETIME                DEFAULT NULL,
    create_by             BIGINT                  DEFAULT NULL,
    update_by             BIGINT                  DEFAULT NULL,
    deleted               TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_result_id (result_id),
    KEY idx_search_time (create_time),
    KEY idx_type_time (query_type, create_time),
    KEY idx_status_time (result_status, create_time),
    KEY idx_normalized_query (query_type, normalized_query_text(191)),
    KEY idx_search_hash (search_key_hash)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户搜索记录与统计数据源';

-- 混合物成分逐项保存，保留用户输入顺序，同时支持组合聚合和报表明细。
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
