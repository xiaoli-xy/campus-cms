# 团队 Git 协作：连接 GitHub + 提交计划

> 项目：校园资讯内容管理系统（campus-cms）
> 仓库：https://github.com/xiaoli-xy/campus-cms
> 这份文档两部分：**怎么连 GitHub**、**每个人提交什么**。

---

# 第一部分：把 IDEA 连上 GitHub

## 0. 开始前确认三件事

| 检查 | 怎么做 |
|---|---|
| 装了 Git | 打开 cmd，输入 `git --version`，有版本号就行 |
| 有 GitHub 账号 | 没有就注册一个 |
| 被加进仓库协作者 | 组长在 `Settings → Collaborators` 邀请你，**你必须在邮件/通知里点 Accept** |

> ⚠️ **即使是公开仓库，不成为协作者也推不上去**，只能看不能传。

---

## 1. 接受邀请

打开 GitHub 首页右上角的**铃铛通知**，或者查邮箱，找到邀请 → 点 **Accept invitation**。

验证：浏览器打开 <https://github.com/xiaoli-xy/campus-cms> 能看到代码，就是加进去了。

---

## 2. IDEA 里登录 GitHub

```
File → Settings → Version Control → GitHub → Add Account → Log in via GitHub
```

会弹出浏览器 → 点 **Authorize** → 回到 IDEA。

> 登录一次之后，提交和推送都不用再输密码（IDEA 会自动用 Token）。

---

## 3. 克隆仓库（**不要用 New Project**）

```
IDEA 欢迎页 → Get from VCS → 粘贴地址 → Clone
```

地址：

```
https://github.com/xiaoli-xy/campus-cms.git
```

> ⚠️ 千万别在 IDEA 里 `New Project` 新建工程，那样会是一个**独立的新仓库**，和别人的永远合不到一起。只能 **Clone**。

---

## 4. 配置自己的身份（**这一步决定提交记录显示谁**）

IDEA 底部点 **`Terminal`**（或 `Alt + F12`），输入：

```cmd
git config user.name "你的名字"
git config user.email "你的邮箱"
```

验证：

```cmd
git config user.name
git config user.email
```

> 邮箱最好用你 GitHub 账号绑定的邮箱，这样 GitHub 上能把提交关联到你的头像和主页。

---

## 5. 切到自己的分支

**方式一（图形）**：IDEA 右下角点 `main` → 在分支列表里选 `feature/你的分支`

**方式二（命令）**：

```cmd
git checkout feature/m1-m4-article-category    ← 甲（组长）用这个
git checkout feature/m2-m3-comment-audit       ← 乙用这个
git checkout feature/m5-m6-attachment-tag      ← 丙用这个
```

验证：

```cmd
git branch --show-current
```

---

## 6. 连接成功的判断标准

终端里这三条都正常，就说明完全连上了：

```cmd
git remote -v
```
→ 输出两行，都是 `https://github.com/xiaoli-xy/campus-cms.git`

```cmd
git branch --show-current
```
→ 显示你自己的分支名

```cmd
git log --oneline -3
```
→ 能看到组长推上去的提交

---

## 7. 日常操作（三句话）

```cmd
git pull                    ← 开工前先拉最新代码
git add .
git commit -m "feat(M3): 补充初审意见必填校验"
git push                    ← 推送
```

IDEA 里对应：`Ctrl+T` 拉取 → `Ctrl+K` 提交 → `Ctrl+Shift+K` 推送。

---

# 第二部分：每个人提交什么

## 路径约定

下表中 `entity/CmsArticle.java` 指
`src/main/java/com/campus/cms/entity/CmsArticle.java`，
其余的 `mapper/` `service/` `controller/` `util/` `dto/` 同理。

`static/` 指 `src/main/webapp/static/`。
`resources/mapper/` 指 `src/main/resources/mapper/`。

## 提交顺序原则

每个模块都按 **实体 → 查询 SQL → 服务 → 接口 → 页面** 的顺序提交，这也是真实的开发顺序：

```
entity + mapper  →  mapper XML  →  service 接口  →  service 实现
→  controller  →  前端页面 + 脚本
```

---

## 一、公共部分（组长，`main` 分支，26 个提交）

> 原则：**一个提交只做一件事**，每个提交控制在 2~9 个文件。

| # | 提交信息 | 提交文件 |
|---|---|---|
| 1 | `chore: 初始化 Maven war 工程与 .gitignore` | `.gitignore` `pom.xml` `README.md` |
| 2 | `feat(db): 21 张表建表脚本与初始化数据` | `sql/data.sql` `sql/schema.sql` |
| 3 | `docs: 选题说明、三人分工与团队协作计划` | `docs/` 整个目录 |
| 4 | `feat(common): SSM 三件套（Spring / SpringMVC / WebInit）` | `config/SpringConfig.java` `SpringMvcConfig.java` `WebInit.java` `MyMetaObjectHandler.java` |
| 5 | `feat(common): 数据源、MyBatis 与日志配置` | `resources/jdbc.properties` `mybatis-config.xml` `logback.xml` |
| 6 | `feat(common): 统一返回结构与分页对象` | `common/Result.java` `PageResult.java` `ArticleStatus.java` |
| 7 | `feat(common): 全局异常统一处理` | `exception/BusinessException.java` `PermissionDeniedException.java` `GlobalExceptionHandler.java` |
| 8 | `feat(common): 密码加盐工具与登录参数校验` | `util/PasswordUtils.java` `dto/LoginDTO.java` `dto/RegisterDTO.java` |
| 9 | `feat(common): 用户角色实体与 Mapper` | `entity/SysUser` `SysRole` `SysUserRole` `SysRolePermission`（4）`mapper/` 对应 4 个 `resources/mapper/SysUserMapper.xml` |
| 10 | `feat(common): 权限与操作日志实体` | `entity/SysPermission` `SysOperationLog`（2）`mapper/` 对应 2 个 |
| 11 | `feat(common): 权限注解与 AOP 校验切面` | `annotation/RequirePermission.java` `aspect/PermissionAspect.java` |
| 12 | `feat(common): 操作日志注解与 AOP 切面` | `annotation/OperationLog.java` `aspect/OperationLogAspect.java` |
| 13 | `feat(common): 登录用户上下文与拦截器` | `context/UserContext.java` `interceptor/LoginInterceptor.java` `UserContextInterceptor.java` |
| 14 | `feat(common): 用户认证服务` | `service/UserService.java` `service/impl/UserServiceImpl.java` |
| 15 | `feat(common): 操作日志与统计服务` | `service/LogService.java` `StatService.java` + 两个 impl（共 4） |
| 16 | `feat(common): 登录注册与用户管理接口` | `controller/AuthController.java` `UserController.java` `PageController.java` |
| 17 | `feat(common): 统计看板与日志查询接口` | `controller/StatController.java` `LogController.java` |
| 18 | `feat(common): 配置 JSP 视图解析器与页面登录拦截` | `config/SpringMvcConfig.java` `interceptor/LoginInterceptor.java` |
| 19 | `feat(common): 页面控制器返回 JSP 视图并按权限渲染菜单` | `controller/PageController.java` |
| 20 | `feat(common-ui): 公共布局片段（顶部栏与权限菜单）` | `WEB-INF/views/common/layout-top.jsp` `layout-bottom.jsp` |
| 21 | `feat(common-ui): 登录页 JSP` | `WEB-INF/views/login.jsp` `static/css/login.css` `static/js/login.js` |
| 22 | `feat(common-ui): 后台首页 JSP（服务端渲染统计）` | `WEB-INF/views/index.jsp` `static/js/index.js` |
| 23 | `feat(common-ui): 操作日志页面` | `WEB-INF/views/log.jsp` `static/js/log.js` |
| 24 | `feat(common-ui): 公共样式与脚本框架` | `static/css/app.css` `static/js/common.js` |
| 25 | `chore: 引入离线前端依赖库` | `static/lib/` 整个目录（4 个） |
| 26 | `fix(common): 统一 JSP 页面编码为 UTF-8` | `WEB-INF/web.xml` |

---

## 二、甲（组长）：文章 + 栏目（`feature/m1-m4-article-category`，11 个提交）

> 甲的模块是所有人的依赖源（M2/M3/M6 都依赖文章），因此甲先提交、先合并，成为基线。

| # | 提交信息 | 提交文件 |
|---|---|---|
| 1 | `feat(M1): 文章与版本快照实体映射` | `entity/CmsArticle.java` `CmsArticleVersion.java` `mapper/CmsArticleMapper.java` `CmsArticleVersionMapper.java` |
| 2 | `feat(M1): 文章列表关联查询与版本查询 SQL` | `resources/mapper/CmsArticleMapper.xml` `CmsArticleVersionMapper.xml` |
| 3 | `feat(M1): 文章服务接口定义` | `service/ArticleService.java` |
| 4 | `feat(M1): 文章服务实现（版本快照、回滚、乐观锁）` | `service/impl/ArticleServiceImpl.java` |
| 5 | `feat(M1): 文章 REST 接口` | `controller/ArticleController.java` |
| 6 | `feat(M1-ui): 文章列表页与详情抽屉` | `WEB-INF/views/article.jsp` `static/js/article.js` |
| 7 | `feat(M1-ui): 文章编辑页与历史版本` | `WEB-INF/views/articleEdit.jsp` `static/js/articleEdit.js` |
| 8 | `feat(M4): 栏目实体与 Mapper` | `entity/CmsCategory.java` `mapper/CmsCategoryMapper.java` |
| 9 | `feat(M4): 栏目服务（物化路径、防环、删除保护）` | `service/CategoryService.java` `service/impl/CategoryServiceImpl.java` |
| 10 | `feat(M4): 栏目 REST 接口` | `controller/CategoryController.java` |
| 11 | `feat(M4-ui): 栏目树管理页` | `WEB-INF/views/category.jsp` `static/js/category.js` |

---

## 三、乙：评论 + 审核（`feature/m2-m3-comment-audit`，13 个提交）

> 乙的两个模块都是「状态流转 + 事务」，技术路线一致。

| # | 提交信息 | 提交文件 |
|---|---|---|
| 1 | `feat(M2): 评论与举报单实体映射` | `entity/CmsComment.java` `CmsCommentReport.java` `mapper/CmsCommentMapper.java` `CmsCommentReportMapper.java` |
| 2 | `feat(M2): 评论与举报查询 SQL` | `resources/mapper/CmsCommentMapper.xml` `CmsCommentReportMapper.xml` |
| 3 | `feat(M2): 敏感词 Trie 树过滤器` | `entity/CmsSensitiveWord.java` `mapper/CmsSensitiveWordMapper.java` `util/SensitiveWordFilter.java` |
| 4 | `feat(M2): 评论服务（敏感词过滤、举报处置）` | `service/CommentService.java` `service/impl/CommentServiceImpl.java` |
| 5 | `feat(M2): 评论与敏感词 REST 接口` | `controller/CommentController.java` `SensitiveWordController.java` |
| 6 | `feat(M2-ui): 评论与举报管理页` | `WEB-INF/views/comment.jsp` `static/js/comment.js` |
| 7 | `feat(M3): 审批任务与审批记录实体` | `entity/CmsAuditTask.java` `CmsAuditRecord.java` `mapper/CmsAuditTaskMapper.java` `CmsAuditRecordMapper.java` |
| 8 | `feat(M3): 待办任务查询 SQL` | `resources/mapper/CmsAuditTaskMapper.xml` |
| 9 | `feat(M3): 状态流转轨迹实体` | `entity/CmsArticleFlow.java` `mapper/CmsArticleFlowMapper.java` |
| 10 | `feat(M3): 下线申请实体与查询 SQL` | `entity/CmsOfflineApply.java` `mapper/CmsOfflineApplyMapper.java` `resources/mapper/CmsOfflineApplyMapper.xml` |
| 11 | `feat(M3): 审核服务（两级审批、回避原则、事务）` | `service/AuditService.java` `service/impl/AuditServiceImpl.java` |
| 12 | `feat(M3): 审核 REST 接口` | `controller/AuditController.java` |
| 13 | `feat(M3-ui): 待办审批与下线申请页` | `WEB-INF/views/audit.jsp` `static/js/audit.js` |

---

## 四、丙：附件 + 标签（`feature/m5-m6-attachment-tag`，13 个提交）

| # | 提交信息 | 提交文件 |
|---|---|---|
| 1 | `feat(M5): 附件实体与 Mapper` | `entity/CmsAttachment.java` `mapper/CmsAttachmentMapper.java` |
| 2 | `feat(M5): 附件列表与下载排行 SQL` | `resources/mapper/CmsAttachmentMapper.xml` |
| 3 | `feat(M5): 上传工具（四道校验、UUID 重命名）` | `util/UploadUtils.java` |
| 4 | `feat(M5): 下载日志与授权申请实体` | `entity/CmsDownloadLog.java` `CmsDownloadApply.java` `mapper/CmsDownloadLogMapper.java` `CmsDownloadApplyMapper.java` |
| 5 | `feat(M5): 授权申请查询 SQL` | `resources/mapper/CmsDownloadApplyMapper.xml` |
| 6 | `feat(M5): 附件服务（MD5 秒传、密级授权、越权防护）` | `service/AttachmentService.java` `service/impl/AttachmentServiceImpl.java` `dto/DownloadFile.java` |
| 7 | `feat(M5): 附件 REST 接口` | `controller/AttachmentController.java` |
| 8 | `feat(M5-ui): 附件管理与授权审批页` | `WEB-INF/views/attachment.jsp` `static/js/attachment.js` |
| 9 | `feat(M6): 标签与文章标签实体` | `entity/CmsTag.java` `CmsArticleTag.java` `mapper/CmsTagMapper.java` `CmsArticleTagMapper.java` |
| 10 | `feat(M6): 标签引用计数刷新 SQL` | `resources/mapper/CmsTagMapper.xml` |
| 11 | `feat(M6): 标签服务` | `service/TagService.java` `service/impl/TagServiceImpl.java` |
| 12 | `feat(M6): 标签与检索 REST 接口` | `controller/TagController.java` `SearchController.java` |
| 13 | `feat(M6-ui): 标签云与检索页` | `WEB-INF/views/search.jsp` `static/js/search.js` |

---

## 五、提交数统计

| 人员 | 模块 | 分支 | 提交数 | 要求 ≥10 |
|---|---|---|---|---|
| 甲（组长） | M1 + M4 + 公共 | `feature/m1-m4-article-category` | 11 + 26 = **37** | ✅ |
| 乙 | M2 + M3 | `feature/m2-m3-comment-audit` | **13** | ✅ |
| 丙 | M5 + M6 | `feature/m5-m6-attachment-tag` | **13** | ✅ |
| 合计 | — | — | **63 个提交 + 3 个合并提交** | — |

---

## 六、时间安排建议

老师要看提交时间，所以**分几天做**，不要一晚全部提交完。

| 时间 | 谁 | 做什么 |
|---|---|---|
| 第 1 天 | 组长 | 公共提交 1~3（骨架、建表、文档），推送 `main` |
| 第 2 天 | 组长 | 公共提交 4~12（配置、统一返回、异常、实体与 Mapper），推送 `main` |
| 第 3 天 | 组长 | 公共提交 13~21（AOP、服务、接口、JSP 骨架），推送 `main`，**建三个分支并推送** |
| 第 4 天 | 组长 | 公共提交 22~26 收尾；组长开始提交 M1 前 4 个 |
| 第 5 天 | 甲/乙/丙 | 组长提交 M1+M4 剩余；乙提交 M2+M3 全部；丙提交 M5+M6 全部 |
| 第 6 天 | 组长 | 三条分支开 Pull Request，按 甲→乙→丙 顺序合入 `main` |
| 第 7 天 | 全员 | 收尾：README、验收清单、答辩演示准备 |

> **关键**：`git push` 不会改变提交时间，时间是在 `commit` 那一刻定下的。所以要"看起来分了几天"，就必须真的分几天提交。

---

## 七、合并（最后一步）

**推荐 Pull Request**（老师能看到谁提交、谁合并）：

1. 仓库页 → `Pull requests` → `New pull request`
2. `base: main` ← `compare: feature/xxx`
3. `Create pull request` → 检查 `Files changed` 只有自己模块的文件
4. `Merge pull request` → `Confirm merge`

三条 PR 都合并后，`main` 就是完整项目，所有人 `git checkout main && git pull` 就能拿到最终版。

---

## 八、常见问题

| 现象 | 原因 | 解决 |
|---|---|---|
| IDEA 推送提示没有远程 | 没配 remote | `git remote add origin <地址>` |
| 推送要密码，输密码报错 | GitHub 不再支持密码 | IDEA 里登录 GitHub，或用 Personal Access Token |
| `! [rejected] non-fast-forward` | 别人先推了 | 先 `git pull` 再 `git push` |
| `Please tell me who you are` | 没配身份 | `git config user.name/email` |
| 项目跑不起来 | 分支里缺别人的模块 | 切到 `main` 后 `git pull`；或在分支上 `git merge main` |
| 提交里出现 `target/`、`.idea/` | `.gitignore` 没生效 | 确认根目录有 `.gitignore`，且没有手动 `git add -f` |
| 中文文件名 add 失败 | 命令行编码问题 | 用 IDEA 勾选文件，或 `git add 目录名` |

---

## 九、每人开工前自检

- [ ] `git branch --show-current` 是**自己的分支**
- [ ] `git config user.name` 是**自己的名字**
- [ ] `git pull` 拉过最新代码
- [ ] IDEA 的 Commit 面板里**没有** `target/`、`.idea/`
