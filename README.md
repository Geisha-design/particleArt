# particleSearch — OSS 文档搜索服务

基于 Spring Boot 3 的文档搜索与资料查找后端服务。文档存储于阿里云 OSS，正文经 Apache Tika 提取后写入 MySQL，利用 MySQL `FULLTEXT` + `ngram` 解析器实现中文全文检索。认证授权采用 Spring Security + JWT，配合 RBAC 权限模型。

## 技术栈

| 领域 | 选型 |
| --- | --- |
| 框架 | Spring Boot 3.2.5 / JDK 17 / Maven |
| 安全 | Spring Security + JWT (jjwt) + RBAC |
| 持久层 | MyBatis-Plus 3.5.5 + MySQL 8 + Druid |
| 缓存 | Redis (JWT 黑名单、缓存) |
| 存储 | 阿里云 OSS SDK |
| 搜索 | MySQL FULLTEXT (ngram 分词) |
| 正文提取 | Apache Tika (PDF/Word/Excel 等) |
| 接口文档 | Knife4j (OpenAPI3) |

## 分层架构

```
请求 → JwtAuthenticationFilter (解析 token / 校验黑名单)
     → SecurityFilterChain (白名单放行 / 认证校验)
     → Controller (@PreAuthorize 方法级鉴权)
     → Service (业务逻辑 / 事务)
     → Mapper (MyBatis-Plus / 全文检索 XML)
     → MySQL / OSS / Redis
```

异常统一由 `GlobalExceptionHandler` 转换为 `R<T>` 标准响应；认证/授权失败由 `RestAuthenticationEntryPoint`(401) 与 `RestAccessDeniedHandler`(403) 输出 JSON。

## 目录结构

```
src/main/java/com/lotus/particlesearch
├── ParticleSearchApplication.java     启动类
├── common
│   ├── result    R / ResultCode / PageResult   统一响应
│   ├── exception BizException / 全局异常处理
│   └── entity    BaseEntity (审计字段 + 逻辑删除)
├── config        Security / MyBatisPlus / Cors / Knife4j 配置
├── security      LoginUser / UserDetailsService / JWT (provider/filter/properties) / handler
├── util          SecurityUtils / FullTextQueryHelper
└── modules
    ├── auth       登录 / 刷新 / 登出
    ├── system     RBAC 实体 (User/Role/Permission) + Mapper
    ├── document   文档上传 / 全文搜索 / 下载 / 删除  ← 核心
    └── oss        OSS 抽象 + 阿里云实现
```

## 权限机制 (RBAC)

五张表：`sys_user` / `sys_role` / `sys_permission` / `sys_user_role` / `sys_role_permission`。

登录时 `UserDetailsServiceImpl` 加载用户的角色编码 (`ROLE_xxx`) 与权限标识 (`doc:search` 等)，注入为 Spring Security 的 `GrantedAuthority`。接口通过 `@PreAuthorize("hasAuthority('doc:upload')")` 做方法级细粒度控制。

## 认证机制 (JWT 双 token)

- 登录返回 `accessToken`(默认 2h) + `refreshToken`(默认 7d)。
- 每个请求经 `JwtAuthenticationFilter` 解析 access token 并填充安全上下文。
- access token 过期后用 refresh token 调 `/auth/refresh` 换新。
- 登出将 access token 写入 Redis 黑名单，存活时间为其剩余有效期，过期自动清理。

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
JWT_SECRET, DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD,
REDIS_HOST, REDIS_PORT, REDIS_PASSWORD,
OSS_ENDPOINT, OSS_ACCESS_KEY_ID, OSS_ACCESS_KEY_SECRET, OSS_BUCKET, OSS_URL_PREFIX
```

## 快速开始

1. 建库并初始化：依次执行 `src/main/resources/db/schema.sql`、`data.sql`
   （MySQL 8.0+；中文分词建议在 `my.cnf` 设置 `ngram_token_size=2`）
2. 启动本地 MySQL / Redis
3. 配置 OSS 相关环境变量
4. `mvn spring-boot:run` 或 `mvn clean package -Pdev` 后运行 jar
5. 访问接口文档：`http://localhost:8080/api/doc.html`

默认账号：`admin / admin123`（管理员，全部权限）、`viewer / admin123`（仅搜索+下载）

## 核心接口

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/auth/login` | 公开 | 登录 |
| POST | `/auth/refresh` | 公开 | 刷新令牌 |
| POST | `/auth/logout` | 登录 | 登出 |
| POST | `/doc/upload` | `doc:upload` | 上传并索引文档 |
| POST | `/doc/search` | `doc:search` | 全文搜索 |
| GET  | `/doc/{id}/download-url` | `doc:download` | 获取预签名下载地址 |
| DELETE | `/doc/{id}` | `doc:delete` | 删除文档 |

> 注：`server.servlet.context-path=/api`，实际路径均带 `/api` 前缀。

## 全文检索说明

用户关键词经 `FullTextQueryHelper.toBooleanMode` 转换为 MySQL 布尔模式安全语法（去保留符号、每词加 `+词*`），再由 `DocumentMapper.xml` 的 `MATCH(title, content, tags) AGAINST(... IN BOOLEAN MODE)` 检索并返回相关度 `score` 排序。

## 后续可扩展

- 数据量增大后可平滑切换 Elasticsearch（`OssService` 与搜索层已抽象为接口）
- 文档正文提取可异步化（MQ + 定时补偿），避免大文件上传阻塞
- 增加文档权限隔离（按 owner / 部门 / 标签做行级数据权限）
