# 校园资讯内容管理系统（Campus CMS）

《JAVA框架技术(一)》课程项目设计 · 三人小组

基于 **SSM（Spring + Spring MVC + MyBatis）** 的内容管理系统，实现「投稿 → 两级审批 → 发布 → 下线」的内容全生命周期管理，配套栏目体系、标签检索、评论互动与附件管理。

> ⚠️ **本项目不使用 Spring Boot**。采用 war 包 + 外部 Tomcat 9 的传统 SSM 部署方式。

---

## 一、技术栈

| 层次 | 选型 | 版本 |
|---|---|---|
| IoC / 事务 | Spring Context / JDBC / TX / Aspects | 5.3.31 |
| Web 层 | Spring MVC | 5.3.31 |
| 持久层 | MyBatis + MyBatis-Plus | 3.5.16 / 3.5.5 |
| 数据库 | MySQL | 8.0+ |
| 连接池 | Druid | 1.2.20 |
| 视图 | **JSP + JSTL**（服务端渲染）+ jQuery / SweetAlert2（离线本地库） | — |
| 容器 | Tomcat | 9.x（Servlet 4.0 / `javax.*`） |
| 构建 | Maven | war |
| JDK | 17 | — |

**没有 `spring-boot-starter-*`，没有 `@SpringBootApplication`，没有 `application.yml`。**

---

## 二、环境要求

- JDK 17
- Maven 3.6+
- MySQL 8.0+
- Tomcat 9.x（**不能是 Tomcat 10+**，Tomcat 10 起包名改为 `jakarta.*`，无法运行本工程）

---

## 三、快速开始

### 1. 建库并导入数据

```sql
CREATE DATABASE campus_cms DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

```bash
mysql -u root -p campus_cms < sql/schema.sql
mysql -u root -p campus_cms < sql/data.sql
```

> `schema.sql` 会先 `DROP TABLE`，可反复执行重置；必须先在 `data.sql` 之前执行。

### 2. 修改数据库连接与上传目录

编辑 `src/main/resources/jdbc.properties`：

```properties
jdbc.url=jdbc:mysql://127.0.0.1:3306/campus_cms?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
jdbc.username=root
jdbc.password=你的密码

file.upload-dir=D:/JAVA/Javaframework/upload/campus-cms   # 改成本机可写目录
file.max-file-size=10485760        # 10MB
file.max-request-size=31457280     # 30MB
```

> 上传根目录会在应用启动时自动创建；若目录不可写，启动日志会打印
> `附件上传根目录不可用：...`，此时上传功能会失败，其它模块不受影响。

### 3. 打包

```bash
mvn clean package -DskipTests
```

产物：`target/campus-cms.war`

### 4. 部署到 Tomcat 9

**方式一（IDEA）**：`Run > Edit Configurations > + > Tomcat Server > Local`，
Deployment 选 `campus-cms:war exploded`，Application context 填 `/campus-cms`。

**方式二（手工）**：把 `campus-cms.war` 复制到 `%TOMCAT_HOME%\webapps\`，启动 Tomcat。

### 5. 访问

```
http://localhost:8080/campus-cms/
```

自动跳转登录页。

---

## 四、测试账号

| 账号 | 密码 | 角色 | 权限数 | 权限范围 |
|---|---|---|---|---|
| `admin` | `123456` | ADMIN 超级管理员 | 19 | 全部 |
| `editor1` | `123456` | EDITOR 栏目编辑 | 9 | 栏目维护、文章新增修改、初审、附件上传、标签、统计 |
| `chief1` | `123456` | CHIEF 总编 | 8 | 终审、下线审批、评论管理、举报处置、附件上传、统计 |
| `zhangsan` | `123456` | USER 普通用户 | 4 | 投稿、编辑自己的稿子、提交审核、上传附件 |

数据库中存的是 `SHA-256(盐 + 密码)`，每个用户独立随机盐，**无明文密码**；
登录校验用 `MessageDigest.isEqual` 做定长时间比较，避免时序侧信道。

---

## 五、功能清单

### 公共模块（组长负责，不占个人模块名额）

| 功能 | 实现要点 |
|---|---|
| 注册 / 登录 / 退出 | SHA-256 加盐、防会话固定（登录后重建 session） |
| RBAC 权限 | 用户 → 用户角色 → 角色权限 → 权限，**四表连接查库**，代码里没有硬编码角色判断 |
| AOP 权限拦截 | `@RequirePermission("article:audit")` + `PermissionAspect` |
| AOP 操作日志 | `@OperationLog` + `OperationLogAspect`，记录操作人/接口/IP/耗时/成功失败 |
| 全局异常 | 业务/权限/校验/404/405/上传超限/兜底 全部收敛为 `{code,message,data}` |
| 参数校验 | DTO 上 `@NotBlank` / `@Size` / `@Email`，`@Valid` 触发 |
| 自动填充 / 逻辑删除 / 乐观锁 | `MetaObjectHandler` + `@TableLogic` + `@Version` |
| 统计看板 | 文章各状态分布、评论、待处理举报、附件、栏目、用户数 |

### M1 文章内容管理（李欣原）

新增/编辑、批量提交审核、批量下架、批量删除、多条件分页、多维排序（白名单防注入）、
**版本快照与一键回滚**、**乐观锁并发冲突检测**、状态流转轨迹。

### M2 评论互动管理（张玉明）

评论发布、**Trie 树敏感词过滤**（替换级 / 拦截级）、评论屏蔽、**举报单处置流程**
（单据化 + 双重回避原则）。

### M3 审核与发布流转（张玉明）

**两级审批**（栏目编辑初审 → 总编终审）、**回避原则**（提交人不能审批自己的文章）、
**待办任务驱动**、审批意见留存、审批耗时统计、越级审批拒绝、**五步原子事务**、下线申请流程。

### M4 栏目分类管理（李欣原）

不限层级栏目树、**物化路径 `cat_path`**（一条 SQL 查整棵子树）、排序、状态启停、
**删除保护**（有子栏目/文章时拒绝）、**防环检测**、栏目文章数聚合统计。

### M5 附件管理（张义书）

上传四道校验（大小/类型/UUID 重命名/路径穿越）、按日期分目录、**MD5 秒传**、
**密级三级**（公开/内部/机密）、**下载授权 + 30 分钟时效令牌**、中文文件名（RFC 5987）、
下载日志按天去重计数、冻结/解冻。

### M6 标签与内容检索（张义书）

标签 CRUD、文章打标、**标签云**（按引用次数映射字号）、按标签检索、关键词全文检索（仅已发布）。

### 前端页面（8 个）

登录页、后台首页看板、栏目管理、文章管理（含详情抽屉/状态轨迹/审批记录/版本历史）、
文章编辑、待办审批、评论与举报、附件管理、标签检索、操作日志。

---

## 六、接口一览

统一前缀 `/api`，统一返回 `{code, message, data}`，`code=200` 表示成功。
业务异常返回 HTTP 200 + `code=400/403/404`；未登录返回 HTTP 401；权限不足返回 HTTP 403。

### 登录与用户

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/api/user/login` | 登录 | 免登录 |
| POST | `/api/user/register` | 注册 | 免登录 |
| POST | `/api/user/logout` | 退出 | 登录 |
| GET | `/api/user/current` | 当前用户 + 角色 + 权限码 | 登录 |
| GET | `/api/users/page` | 用户分页 | `user:manage` |
| GET | `/api/users/roles` | 角色下拉 | `user:manage` |
| PUT | `/api/users/{userId}/roles/{roleId}` | 分配角色 | `user:assign` |

### 栏目

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/api/categories/page` · `/tree` · `/enabled` | 分页 / 树 / 启用列表 | 登录 |
| POST | `/api/categories` | 新增 | `category:add` |
| PUT | `/api/categories/{id}` | 修改（含子树路径重算） | `category:edit` |
| PUT | `/api/categories/{id}/status` | 启停切换 | `category:edit` |
| DELETE | `/api/categories/{id}` | 删除（带保护） | `category:delete` |

### 文章

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/api/articles?page&size&keyword&categoryId&status&sortField&asc` | 多条件分页 | 登录 |
| GET | `/api/articles/{id}` | 详情（累加浏览量） | 登录 |
| POST | `/api/articles` | 新增（存为草稿） | `article:add` |
| PUT | `/api/articles/{id}` | 修改（需 `version`） | `article:edit` |
| PUT | `/api/articles/batch-submit` | 批量提交审核 | `article:submit` |
| PUT | `/api/articles/batch-offline` | 批量下架 | `article:offline` |
| DELETE | `/api/articles/batch-delete` · `/{id}` | 批量 / 单个删除 | `article:delete` |
| GET | `/api/articles/{id}/versions` | 历史版本 | 登录 |
| PUT | `/api/articles/{id}/rollback/{versionNo}` | 回滚到指定版本 | `article:edit` |
| GET | `/api/articles/{id}/flows` | 状态轨迹 | 登录 |
| POST | `/api/articles/{id}/offline-apply` | 申请下线 | 登录 |
| PUT / GET | `/api/articles/{id}/tags` | 绑定 / 查询标签 | `article:edit` / 登录 |

### 审核

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/api/audit/tasks` · `/tasks/count` | 我的待办 / 数量 | 登录 |
| PUT | `/api/audit/tasks/{id}/approve` · `/reject` | 审批通过 / 驳回 | `article:audit` |
| GET | `/api/audit/records/{articleId}` · `/flows/{articleId}` | 审批记录 / 轨迹 | 登录 |
| GET | `/api/audit/offline-applies` | 下线申请分页 | 登录 |
| PUT | `/api/audit/offline-applies/{id}/approve` · `/reject` | 审批下线 | `article:offline` |
| GET | `/api/audit/status-dict` | 状态字典 | 登录 |

### 评论与举报

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/api/comments?articleId` | 文章评论 | 登录 |
| POST | `/api/comments` | 发表评论（敏感词过滤） | 登录 |
| DELETE | `/api/comments/{id}` | 删除自己的评论 | 登录 |
| GET | `/api/comments/admin` | 管理端评论列表 | `comment:manage` |
| PUT | `/api/comments/{id}/shield` | 屏蔽评论 | `comment:manage` |
| POST | `/api/comments/{id}/report` | 举报评论 | 登录 |
| GET | `/api/reports` | 举报单分页 | `report:handle` |
| PUT | `/api/reports/{id}/handle` | 处置举报单 | `report:handle` |
| GET / POST / DELETE | `/api/sensitive-words` | 敏感词库 CRUD | `comment:manage` |

### 附件

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/api/attachments/upload` | 上传（multipart，字段 `file`） | `attachment:upload` |
| GET | `/api/attachments` · `/top` · `/allowed-extensions` | 列表 / 下载排行 / 允许后缀 | 登录 |
| GET | `/api/attachments/{id}/download` | 下载（密级校验 + 中文名） | 登录 |
| PUT | `/api/attachments/{id}/status` | 冻结 / 解冻 | 本人或 `attachment:approve` |
| DELETE | `/api/attachments/{id}` | 删除 | 本人或 `attachment:approve` |
| POST | `/api/attachments/{id}/apply` | 申请下载授权 | 登录 |
| GET | `/api/attachments/applies` | 授权申请分页 | `attachment:approve` |
| PUT | `/api/attachments/applies/{id}/approve` · `/reject` | 审批授权 | `attachment:approve` |

### 标签、检索、统计、日志

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/api/tags` · `/cloud` · `/{tagId}/articles` | 标签 / 标签云 / 按标签查文章 | 登录 |
| POST / PUT / DELETE | `/api/tags...` | 标签 CRUD | `tag:manage` |
| GET | `/api/search?keyword=` | 全文检索（仅已发布） | 登录 |
| GET | `/api/stats/overview` · `/category-distribution` | 统计看板 | 登录 |
| GET | `/api/logs` | 操作日志 | `log:view` |

---

## 七、目录结构

```
campus-cms/
├── pom.xml
├── README.md
├── sql/
│   ├── schema.sql                    # 21 张表（外键 32 个 + 索引）
│   └── data.sql                      # 测试数据（密码为加盐哈希）
├── docs/
│   └── 分工与主题说明.md
└── src/main/
    ├── java/com/campus/cms/
    │   ├── annotation/               # @RequirePermission / @OperationLog
    │   ├── aspect/                   # 权限切面 / 操作日志切面
    │   ├── common/                   # Result / PageResult / ArticleStatus
    │   ├── config/                   # SpringConfig / SpringMvcConfig / WebInit / MyMetaObjectHandler
    │   ├── context/                  # UserContext（ThreadLocal）
    │   ├── controller/               # 10 个控制器
    │   ├── dto/                      # LoginDTO / RegisterDTO / DownloadFile
    │   ├── entity/                   # 21 个实体
    │   ├── exception/                # 业务异常 / 权限异常 / 全局处理
    │   ├── interceptor/              # LoginInterceptor / UserContextInterceptor
    │   ├── mapper/                   # 21 个 Mapper 接口
    │   ├── service/ + impl/          # 9 个服务
    │   └── util/                     # PasswordUtils / UploadUtils / SensitiveWordFilter
    ├── resources/
    │   ├── jdbc.properties
    │   ├── mybatis-config.xml
    │   ├── logback.xml
    │   └── mapper/                   # 10 个 mapper XML（SQL 全部在此）
    └── webapp/static/
        ├── login.html / index.html
        ├── category / article / articleEdit / audit / comment / attachment / search / log
        ├── css/  js/
        └── lib/                      # 离线 Bootstrap / jQuery / SweetAlert2
```

---

## 八、数据表（21 张）

| 归属 | 表 |
|---|---|
| 公共（6） | `sys_user` `sys_role` `sys_permission` `sys_user_role` `sys_role_permission` `sys_operation_log` |
| 甲（5） | `cms_article` `cms_article_version` `cms_comment` `cms_comment_report` `cms_sensitive_word` |
| 乙（5） | `cms_category` `cms_audit_task` `cms_audit_record` `cms_article_flow` `cms_offline_apply` |
| 丙（5） | `cms_attachment` `cms_download_log` `cms_download_apply` `cms_tag` `cms_article_tag` |

**六表关联**：`sys_user` → `sys_user_role` → `sys_role_permission` → `sys_permission`，
配合 `cms_article` → `cms_category` 与 `sys_operation_log` → `sys_user`。

---

## 九、几个容易踩的坑（都已处理，改代码时注意别破坏）

| 坑 | 现象 | 正确处理 |
|---|---|---|
| 切面写在根容器 | `@RequirePermission` 完全不生效，但不报错 | 切面必须在 MVC 子容器，`SpringConfig` 已用正则排除 `aspect` 包 |
| 忘记配 `MetaObjectHandler` | 插入时 `create_time` 为 null 报错 | `SpringConfig.globalConfig()` 里 `setMetaObjectHandler(...)` |
| 用了原生 `SqlSessionFactoryBean` | 分页/乐观锁/逻辑删除全部静默失效 | 必须用 `MybatisSqlSessionFactoryBean` |
| mapper XML namespace 写错 | 启动报 `Invalid bound statement` | namespace 必须等于接口全限定名 |
| 忘记清 `ThreadLocal` | 线程复用导致用户串号 | `UserContextInterceptor.afterCompletion` 里 `clear()` |
| 接口地址写死 `/api/...` | 部署到子路径后 404 | 前端从 `location.pathname` 推导上下文路径 |
| 自定义 XML 手写 SQL | 逻辑删除条件不会自动加 | 手写 SQL 里必须显式带 `deleted = 0` |
| `List.of(...).contains(null)` | 抛 NPE | 排序白名单先判 null 再 `contains` |
| 上传目录不可写 | 上传报"文件保存失败" | 启动时会校验并打日志，检查 `file.upload-dir` |

---

## 十、构建命令

```bash
mvn clean compile                 # 编译
mvn clean package -DskipTests     # 打包 war
```

若本机 Maven 本地仓库不可写，可指定仓库位置：

```bash
mvn clean package -DskipTests -Dmaven.repo.local=D:/maven-repo
```
