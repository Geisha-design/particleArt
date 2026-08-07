# hazchem-assistant — 危化品智能判定助手

基于 Spring Boot 3 的公益危化品智能判定后端服务。文档存储于阿里云 OSS，正文经 Apache Tika 提取后写入 MySQL，利用 MySQL `FULLTEXT` + `ngram` 解析器实现中文全文检索。当前版本不设置注册、登录、鉴权流程，内容接口可直接访问。

## 技术栈

| 领域 | 选型 |
| --- | --- |
| 框架 | Spring Boot 3.2.5 / JDK 17 / Maven |
| 持久层 | MyBatis-Plus 3.5.5 + MySQL 8 + Druid |
| 缓存 | Redis (业务缓存，可按需使用) |
| 存储 | 阿里云 OSS SDK |
| 搜索 | MySQL FULLTEXT (ngram 分词) |
| 正文提取 | Apache Tika (PDF/Word/Excel 等) |
| 报表导出 | Apache POI (XLSX) |
| 接口文档 | Knife4j (OpenAPI3) |

## 分层架构

```
请求 → Controller
     → Service (业务逻辑 / 事务)
     → Mapper (MyBatis-Plus / 全文检索 XML)
     → MySQL / OSS / Redis
```

异常统一由 `GlobalExceptionHandler` 转换为 `R<T>` 标准响应。

## 目录结构

```
src/main/java/com/lotus/hazchemassistant
├── HazchemAssistantApplication.java     启动类
├── common
│   ├── result    R / ResultCode / PageResult   统一响应
│   ├── exception BizException / 全局异常处理
│   └── entity    BaseEntity (审计字段 + 逻辑删除)
├── config        MyBatisPlus / Cors / Knife4j 配置
├── util          FullTextQueryHelper
└── modules
    ├── document   文档上传 / 全文搜索 / 下载 / 删除
    ├── feedback   用户反馈采集
    ├── hazchem    纯净物 / 混合物危化品判定
    ├── searchstats 搜索内容采集 / 统计 / 报表导出
    └── oss        OSS 抽象 + 阿里云实现
```

## 多环境配置

`application.yml` 为主配置（公共项），通过 `spring.profiles.active` 切换：

| 环境 | 文件 | 特点 |
| --- | --- | --- |
| 开发 | `application-dev.yml` | 本地连接，SQL 打印，开放 Swagger/Druid 监控 |
| 测试 | `application-test.yml` | 敏感信息走环境变量，日志写文件 |
| 生产 | `application-prod.yml` | 全部走环境变量，关闭 Swagger/Druid，收紧日志 |

构建时指定 profile（`@profile.active@` 由 Maven 资源过滤注入）：

```bash
mvn clean package -Pdev    # 默认
mvn clean package -Ptest
mvn clean package -Pprod
```

运行时也可覆盖：`java -jar hazchem-assistant.jar --spring.profiles.active=prod`

生产环境敏感变量（务必通过环境变量注入，切勿明文）：

```
DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD,
REDIS_HOST, REDIS_PORT, REDIS_PASSWORD,
OSS_ENDPOINT, OSS_ACCESS_KEY_ID, OSS_ACCESS_KEY_SECRET, OSS_BUCKET, OSS_URL_PREFIX,
MINIPROGRAM_SHOW_TEST_VERSION
```

## 快速开始

1. 建库并初始化：依次执行 `src/main/resources/db/schema.sql`、`data.sql`
   （MySQL 8.0+；中文分词建议在 `my.cnf` 设置 `ngram_token_size=2`）
   已有数据库升级时，需执行 `schema.sql` 中的 `user_feedback` 建表语句，并执行
   `src/main/resources/db/upgrade_search_statistics.sql` 创建搜索统计相关表。
2. 启动本地 MySQL（Redis 当前仅作为可选业务缓存）
3. 可选：配置 OSS 相关环境变量（不配置也可启动项目，但上传、下载、删除 OSS 文件功能不可用）

```bash
export OSS_ENDPOINT=oss-cn-hangzhou.aliyuncs.com
export OSS_ACCESS_KEY_ID=你的AccessKeyId
export OSS_ACCESS_KEY_SECRET=你的AccessKeySecret
export OSS_BUCKET=你的BucketName
export OSS_URL_PREFIX=https://你的BucketName.oss-cn-hangzhou.aliyuncs.com
```

4. `mvn spring-boot:run` 或 `mvn clean package -Pdev` 后运行 jar
5. 默认访问接口文档：`http://localhost:8083/hazardous/doc.html`

## 核心接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/doc/upload` | 上传并索引文档 |
| POST | `/doc/search` | 全文搜索 |
| GET  | `/doc/{id}/download-url` | 获取预签名下载地址 |
| DELETE | `/doc/{id}` | 删除文档 |
| POST | `/feedback` | 提交使用反馈；反馈内容必填，联系方式选填 |
| GET | `/mini-program/config` | 获取小程序公开配置，包括首页“测试版本”标识开关 |
| POST | `/hazchem/pure/search` | 纯净物查询：按商品正式学名、别名或 CAS 号精确匹配《危险化学品目录》 |
| POST | `/hazchem/mixture/search` | 混合物查询：按商品名称匹配历年进口报关单，按主要成分匹配《危险化学品目录》 |
| POST | `/search-statistics/records` | 分页查询搜索记录与混合物成分明细 |
| POST | `/search-statistics/overview` | 查询搜索次数、趋势、热门内容与热门组合 |
| POST | `/search-statistics/export` | 按筛选条件导出 XLSX 统计报表，最多 20000 条 |

> 注：默认 `server.servlet.context-path=/hazardous`，实际路径均带 `/hazardous` 前缀。

## 危化品判定接口

### 纯净物查询

请求：

```json
{
  "keyword": "苯"
}
```

判定逻辑：

- `keyword` 与 `base_hazardous_chemical_catalog.chemical_name` 或 `chemical_alias` 中的某个别名标准化后完全一致，或与 `cas_no` 完全一致：返回“该商品已被列入《危险化学品目录》，请按照要求规范申报”。
- 未命中目录时，以标准化后的商品名称与 `import_dangerous_chemical_samples.g_name` 精确比对；命中历年进口报关单数据：返回“该商品涉危风险较高，请按照要求规范申报。”。
- 目录和历年进口报关单数据均未命中：返回“未找到相关资料”。
- 所有结果均返回海关总署 2020 年第 129 号公告、2023 年第 29 号公告及申报提示。

### 混合物查询

请求：

```json
{
  "productName": "石油混合二甲苯",
  "components": [
    {
      "name": "乙苯",
      "casNo": "100-41-4",
      "contentPercent": 15.5
    }
  ]
}
```

判定逻辑按以下优先级执行，命中上级规则后立即返回：

1. `productName` 与 `base_hazardous_chemical_catalog.chemical_name` 的标准名称完全一致：返回“该商品已被列入《危险化学品目录》，请按照要求规范申报”。不会继续执行 2828 清单、报关单和成分含量判定。
2. `productName` 与随应用发布的 `hazchem/mixture-2828-common-products.tsv` 品名或别名完全一致：返回 2828 项常见商品提示，说明序号 2828 是类属条目，需按闪点标准进一步确认。该清单来源于《危险化学品目录》第2828项常见商品清单.docx。
3. 主商品名称命中历年进口报关单数据，或任一主要成分与目录化学品完全匹配（覆盖“报关单+成分命中”“仅报关单命中”“仅成分命中”三种情况）：返回“该商品涉危风险较高，请按照要求规范申报。如对该商品货物属性存在疑问，可委托具有法定资质的检测机构开展危险特性分类鉴别，出具正式的危险特性分类鉴别报告。”。
4. 主商品名称未命中目录及历年进口报关单数据，且主要成分均未命中目录：返回“未在数据库找到相关资料。如对该商品货物属性存在疑问，可委托具有法定资质的检测机构开展危险特性分类鉴别，出具正式危险特性分类鉴别报告”。

`components` 最多 6 项；`contentPercent` 为可选字段，用于提示“主要成分均列入目录且质量比或体积比之和不小于 70%”的规则命中依据。目录精准命中和 2828 清单命中会跳过该提示。

### 基础数据

危化品判定依赖两张基础表：

- `base_hazardous_chemical_catalog`：危险化学品目录基础数据，可由仓库根目录 `base_hazardous_chemical_catalog*.sql` 导入。
- `import_dangerous_chemical_samples`：历年进口报关单危险化学品样例，可由仓库根目录 `outputs/import_dangerous_chemicals_base.sql` 中同名表数据导入到当前业务库。

混合物 2828 项常见商品清单随后端资源 `src/main/resources/hazchem/mixture-2828-common-products.tsv` 发布，无需额外建表；该资源已从《危险化学品目录》第2828项常见商品清单.docx 的 88 条品名/别名记录整理而来。

## 搜索数据统计

纯净物和混合物判定成功返回后，后台会以独立事务记录本次搜索；统计写入失败只记录错误日志，
不影响原有判定结果返回。纯净物保存用户搜索关键词，混合物同时保存商品名称、成分名称、CAS 号、
含量和原始输入顺序。规范化搜索键用于聚合重复内容，混合物组合在统计时不受成分输入顺序影响。

统计相关表：

- `search_query_record`：每次搜索的主记录、判定结果快照及规范化统计键。
- `search_query_component`：混合物组合的逐项成分明细。

三个后台接口使用相同的筛选请求，例如：

```json
{
  "startDate": "2026-07-01",
  "endDate": "2026-07-31",
  "queryType": "mixture",
  "resultStatus": "danger",
  "keyword": "乙醇",
  "current": 1,
  "size": 20,
  "topN": 10
}
```

- 日期范围包含开始、结束当天；`queryType` 支持 `pure`、`mixture`，结果状态支持
  `safe`、`warning`、`danger`、`unknown`。
- 总览返回总搜索数、分类/状态计数、唯一搜索数、唯一组合数、每日趋势、热门搜索及热门组合。
- Excel 报表包含“统计概览”“搜索明细”“组合成分明细”三个工作表；超过 20000 条时要求缩小筛选范围。

## 全文检索说明

用户关键词经 `FullTextQueryHelper.toBooleanMode` 转换为 MySQL 布尔模式安全语法（去保留符号、每词加 `+词*`），再由 `DocumentMapper.xml` 的 `MATCH(title, content, tags) AGAINST(... IN BOOLEAN MODE)` 检索并返回相关度 `score` 排序。

## 后续可扩展

- 数据量增大后可平滑切换 Elasticsearch（`OssService` 与搜索层已抽象为接口）
- 文档正文提取可异步化（MQ + 定时补偿），避免大文件上传阻塞
