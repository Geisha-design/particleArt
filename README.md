# particleSearch — OSS 文档搜索服务

基于 Spring Boot 3 的公益文档搜索与资料查找后端服务。文档存储于阿里云 OSS，正文经 Apache Tika 提取后写入 MySQL，利用 MySQL `FULLTEXT` + `ngram` 解析器实现中文全文检索。当前版本不设置注册、登录、鉴权流程，内容接口可直接访问。

## 技术栈

| 领域 | 选型 |
| --- | --- |
| 框架 | Spring Boot 3.2.5 / JDK 17 / Maven |
| 持久层 | MyBatis-Plus 3.5.5 + MySQL 8 + Druid |
| 缓存 | Redis (业务缓存，可按需使用) |
| 存储 | 阿里云 OSS SDK |
| 搜索 | MySQL FULLTEXT (ngram 分词) |
| 正文提取 | Apache Tika (PDF/Word/Excel 等) |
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
src/main/java/com/lotus/particlesearch
├── ParticleSearchApplication.java     启动类
├── common
│   ├── result    R / ResultCode / PageResult   统一响应
│   ├── exception BizException / 全局异常处理
│   └── entity    BaseEntity (审计字段 + 逻辑删除)
├── config        MyBatisPlus / Cors / Knife4j 配置
├── util          FullTextQueryHelper
└── modules
    ├── document   文档上传 / 全文搜索 / 下载 / 删除  ← 核心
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

运行时也可覆盖：`java -jar particleSearch.jar --spring.profiles.active=prod`

生产环境敏感变量（务必通过环境变量注入，切勿明文）：

```
DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD,
REDIS_HOST, REDIS_PORT, REDIS_PASSWORD,
OSS_ENDPOINT, OSS_ACCESS_KEY_ID, OSS_ACCESS_KEY_SECRET, OSS_BUCKET, OSS_URL_PREFIX
```

## 快速开始

1. 建库并初始化：依次执行 `src/main/resources/db/schema.sql`、`data.sql`
   （MySQL 8.0+；中文分词建议在 `my.cnf` 设置 `ngram_token_size=2`）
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
5. 访问接口文档：`http://localhost:8080/api/doc.html`

## 核心接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/doc/upload` | 上传并索引文档 |
| POST | `/doc/search` | 全文搜索 |
| GET  | `/doc/{id}/download-url` | 获取预签名下载地址 |
| DELETE | `/doc/{id}` | 删除文档 |

> 注：`server.servlet.context-path=/api`，实际路径均带 `/api` 前缀。

## 全文检索说明

用户关键词经 `FullTextQueryHelper.toBooleanMode` 转换为 MySQL 布尔模式安全语法（去保留符号、每词加 `+词*`），再由 `DocumentMapper.xml` 的 `MATCH(title, content, tags) AGAINST(... IN BOOLEAN MODE)` 检索并返回相关度 `score` 排序。

## 后续可扩展

- 数据量增大后可平滑切换 Elasticsearch（`OssService` 与搜索层已抽象为接口）
- 文档正文提取可异步化（MQ + 定时补偿），避免大文件上传阻塞
