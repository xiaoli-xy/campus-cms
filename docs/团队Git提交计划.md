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
git checkout feature/m1-m2-article-comment      ← 甲用这个
git checkout feature/m3-m4-audit-category       ← 乙用这个
git checkout feature/m5-m6-attachment-tag       ← 丙用这个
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

## 一、公共部分（组长，`main` 分支，9 个提交）

| # | 提交信息 | 提交文件 |
|---|---|---|
| 1 | `chore: 初始化 Maven war 工程与 .gitignore` | `.gitignore` `pom.xml` `README.md` |
| 2 | `feat(db): 21 张表建表脚本与初始化数据` | `sql/` 整个目录 |
| 3 | `docs: 选题说明、三人分工与协作流程` | `docs/` 整个目录 |
| 4 | `feat(common): SSM 配置、统一返回、全局异常、密码工具` | `config/`(4) `common/`(3) `exception/`(3) `util/PasswordUtils.java` `dto/LoginDTO.java` `dto/RegisterDTO.java` `resources/jdbc.properties` `mybatis-config.xml` `logback.xml` `resources/mapper/SysUserMapper.xml` |
| 5 | `feat(common): AOP 权限校验与操作日志` | `annotation/`(2) `aspect/`(2) `context/`(1) `interceptor/`(2) |
| 6 | `feat(common): 系统实体与 Mapper` | `entity/SysUser` `SysRole` `SysPermission` `SysUserRole` `SysRolePermission` `SysOperationLog`（6）`mapper/` 对应 6 个 |
| 7 | `feat(common): 登录注册与用户管理接口` | `service/UserService*` `LogService*` `StatService*`（含 impl，6 个）`controller/AuthController` `UserController` `PageController` `LogController` `StatController`（5） |
| 8 | `feat(common-ui): 登录页与后台框架` | `static/login.html` `index.html` `css/app.css` `css/login.css` `js/common.js` `js/login.js` `js/index.js` `lib/` 目录 |
| 9 | `feat(common-ui): 操作日志页` | `static/log.html` `js/log.js` |

---

## 二、甲：文章 + 评论（`feature/m1-m2-article-comment`，13 个提交）

| # | 提交信息 | 提交文件 |
|---|---|---|
| 1 | `feat(M1): 文章与版本快照实体映射` | `entity/CmsArticle.java` `CmsArticleVersion.java` `mapper/CmsArticleMapper.java` `CmsArticleVersionMapper.java` |
| 2 | `feat(M1): 文章列表关联查询与版本查询 SQL` | `resources/mapper/CmsArticleMapper.xml` `CmsArticleVersionMapper.xml` |
| 3 | `feat(M1): 文章服务接口定义` | `service/ArticleService.java` |
| 4 | `feat(M1): 文章服务实现（版本快照、回滚、乐观锁）` | `service/impl/ArticleServiceImpl.java` |
| 5 | `feat(M1): 文章 REST 接口` | `controller/ArticleController.java` |
| 6 | `feat(M1-ui): 文章列表页与详情抽屉` | `static/article.html` `js/article.js` |
| 7 | `feat(M1-ui): 文章编辑页与历史版本` | `static/articleEdit.html` `js/articleEdit.js` |
| 8 | `feat(M2): 评论与举报单实体映射` | `entity/CmsComment.java` `CmsCommentReport.java` `mapper/CmsCommentMapper.java` `CmsCommentReportMapper.java` |
| 9 | `feat(M2): 评论与举报查询 SQL` | `resources/mapper/CmsCommentMapper.xml` `CmsCommentReportMapper.xml` |
| 10 | `feat(M2): 敏感词 Trie 树过滤器` | `entity/CmsSensitiveWord.java` `mapper/CmsSensitiveWordMapper.java` `util/SensitiveWordFilter.java` |
| 11 | `feat(M2): 评论服务（敏感词过滤、举报处置）` | `service/CommentService.java` `service/impl/CommentServiceImpl.java` |
| 12 | `feat(M2): 评论与敏感词 REST 接口` | `controller/CommentController.java` `SensitiveWordController.java` |
| 13 | `feat(M2-ui): 评论与举报管理页` | `static/comment.html` `js/comment.js` |

---

## 三、乙：栏目 + 审核（`feature/m3-m4-audit-category`，11 个提交）

| # | 提交信息 | 提交文件 |
|---|---|---|
| 1 | `feat(M4): 栏目实体与 Mapper` | `entity/CmsCategory.java` `mapper/CmsCategoryMapper.java` |
| 2 | `feat(M4): 栏目服务（物化路径、防环、删除保护）` | `service/CategoryService.java` `service/impl/CategoryServiceImpl.java` |
| 3 | `feat(M4): 栏目 REST 接口` | `controller/CategoryController.java` |
| 4 | `feat(M4-ui): 栏目树管理页` | `static/category.html` `js/category.js` |
| 5 | `feat(M3): 审批任务与审批记录实体` | `entity/CmsAuditTask.java` `CmsAuditRecord.java` `mapper/CmsAuditTaskMapper.java` `CmsAuditRecordMapper.java` |
| 6 | `feat(M3): 待办任务查询 SQL` | `resources/mapper/CmsAuditTaskMapper.xml` |
| 7 | `feat(M3): 状态流转轨迹实体` | `entity/CmsArticleFlow.java` `mapper/CmsArticleFlowMapper.java` |
| 8 | `feat(M3): 下线申请实体与查询 SQL` | `entity/CmsOfflineApply.java` `mapper/CmsOfflineApplyMapper.java` `resources/mapper/CmsOfflineApplyMapper.xml` |
| 9 | `feat(M3): 审核服务（两级审批、回避原则、事务）` | `service/AuditService.java` `service/impl/AuditServiceImpl.java` |
| 10 | `feat(M3): 审核 REST 接口` | `controller/AuditController.java` |
| 11 | `feat(M3-ui): 待办审批与下线申请页` | `static/audit.html` `js/audit.js` |

---

## 四、丙（组长）：附件 + 标签（`feature/m5-m6-attachment-tag`，13 个提交）

| # | 提交信息 | 提交文件 |
|---|---|---|
| 1 | `feat(M5): 附件实体与 Mapper` | `entity/CmsAttachment.java` `mapper/CmsAttachmentMapper.java` |
| 2 | `feat(M5): 附件列表与下载排行 SQL` | `resources/mapper/CmsAttachmentMapper.xml` |
| 3 | `feat(M5): 上传工具（四道校验、UUID 重命名）` | `util/UploadUtils.java` |
| 4 | `feat(M5): 下载日志与授权申请实体` | `entity/CmsDownloadLog.java` `CmsDownloadApply.java` `mapper/CmsDownloadLogMapper.java` `CmsDownloadApplyMapper.java` |
| 5 | `feat(M5): 授权申请查询 SQL` | `resources/mapper/CmsDownloadApplyMapper.xml` |
| 6 | `feat(M5): 附件服务（MD5 秒传、密级授权、越权防护）` | `service/AttachmentService.java` `service/impl/AttachmentServiceImpl.java` `dto/DownloadFile.java` |
| 7 | `feat(M5): 附件 REST 接口` | `controller/AttachmentController.java` |
| 8 | `feat(M5-ui): 附件管理与授权审批页` | `static/attachment.html` `js/attachment.js` |
| 9 | `feat(M6): 标签与文章标签实体` | `entity/CmsTag.java` `CmsArticleTag.java` `mapper/CmsTagMapper.java` `CmsArticleTagMapper.java` |
| 10 | `feat(M6): 标签引用计数刷新 SQL` | `resources/mapper/CmsTagMapper.xml` |
| 11 | `feat(M6): 标签服务` | `service/TagService.java` `service/impl/TagServiceImpl.java` |
| 12 | `feat(M6): 标签与检索 REST 接口` | `controller/TagController.java` `SearchController.java` |
| 13 | `feat(M6-ui): 标签云与检索页` | `static/search.html` `js/search.js` |

---

## 五、提交数统计

| 人员 | 分支 | 提交数 | 要求 ≥10 |
|---|---|---|---|
| 甲 | `feature/m1-m2-article-comment` | 13 | ✅ |
| 乙 | `feature/m3-m4-audit-category` | 11 | ✅ |
| 丙（组长） | `feature/m5-m6-attachment-tag` + 公共 9 | 22 | ✅ |
| 合计 | — | **46 个提交 + 3 个合并提交** | — |

---

## 六、时间安排建议

老师要看提交时间，所以**分几天做**，不要一晚全部提交完。

| 时间 | 谁 | 做什么 |
|---|---|---|
| 第 1 天 | 组长 | 公共提交 1~3，推送 `main` |
| 第 2 天 | 组长 | 公共提交 4~9，推送 `main`，建三个分支并推送 |
| 第 3 天 | 甲/乙/丙 | 各自分支：前一半模块（甲做 M1 的 7 个、乙做 M4 的 4 个、丙做 M5 的 8 个） |
| 第 4 天 | 甲/乙/丙 | 各自分支：后一半模块，推送 |
| 第 5 天 | 组长 | 三个分支开 Pull Request 合入 `main` |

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
