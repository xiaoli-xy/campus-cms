-- ============================================================================
-- 校园资讯内容管理系统 · 建表脚本
-- 数据库：MySQL 8.0+  字符集：utf8mb4
-- 共 21 张表：公共模块 6 张 + 业务模块 15 张
--
-- 表清单
--   公共（丙/乙/甲）：sys_user / sys_role / sys_permission / sys_user_role / sys_role_permission / sys_operation_log
--   甲（5 张）：cms_article / cms_article_version / cms_comment / cms_comment_report / cms_sensitive_word
--   乙（5 张）：cms_category / cms_audit_task / cms_audit_record / cms_article_flow / cms_offline_apply
--   丙（5 张）：cms_attachment / cms_download_log / cms_download_apply / cms_tag / cms_article_tag
--
-- 设计约定（全表统一）
--   1. 主键统一 BIGINT AUTO_INCREMENT，命名 <表名>_id
--   2. 逻辑删除：deleted TINYINT，0 未删 / 1 已删，配合 MyBatis-Plus @TableLogic
--   3. 审计字段：create_time / update_time，由 MetaObjectHandler 自动填充
--   4. 乐观锁：需要并发编辑的表加 version INT
--   5. 外键：全部显式声明，保证引用完整性（评分表要求「主键、外键、索引规范」）
--   6. 索引：所有外键列 + 高频查询条件列
-- ============================================================================

SET NAMES utf8mb4;

-- 按依赖反序删除，便于反复执行
DROP TABLE IF EXISTS cms_download_apply;
DROP TABLE IF EXISTS cms_download_log;
DROP TABLE IF EXISTS cms_attachment;
DROP TABLE IF EXISTS cms_article_tag;
DROP TABLE IF EXISTS cms_tag;
DROP TABLE IF EXISTS cms_offline_apply;
DROP TABLE IF EXISTS cms_article_flow;
DROP TABLE IF EXISTS cms_audit_record;
DROP TABLE IF EXISTS cms_audit_task;
DROP TABLE IF EXISTS cms_sensitive_word;
DROP TABLE IF EXISTS cms_comment_report;
DROP TABLE IF EXISTS cms_comment;
DROP TABLE IF EXISTS cms_article_version;
DROP TABLE IF EXISTS cms_article;
DROP TABLE IF EXISTS cms_category;
DROP TABLE IF EXISTS sys_operation_log;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role;


-- ============================================================================
-- 一、公共模块：用户 / 角色 / 权限 / 用户角色 / 操作日志
-- ============================================================================

CREATE TABLE sys_role (
    role_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    role_name   VARCHAR(50)  NOT NULL                COMMENT '角色名称：超级管理员/栏目编辑/总编/普通用户',
    role_code   VARCHAR(50)  NOT NULL                COMMENT '角色编码：ADMIN/EDITOR/CHIEF/USER',
    description VARCHAR(200)          DEFAULT NULL    COMMENT '角色说明',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (role_id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

CREATE TABLE sys_permission (
    perm_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '权限ID',
    perm_name   VARCHAR(50)  NOT NULL                COMMENT '权限名称：如「文章审核」',
    perm_code   VARCHAR(100) NOT NULL                COMMENT '权限编码：如 article:audit',
    perm_type   VARCHAR(20)  NOT NULL DEFAULT 'BUTTON' COMMENT '权限类型：MENU菜单 / BUTTON按钮',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (perm_id),
    UNIQUE KEY uk_perm_code (perm_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权限表';

CREATE TABLE sys_user (
    user_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(50)  NOT NULL                COMMENT '登录账号',
    password    VARCHAR(64)  NOT NULL                COMMENT '密码哈希：SHA-256(盐+明文)，禁止明文存储',
    salt        VARCHAR(16)  NOT NULL                COMMENT '密码盐：每用户独立随机16位十六进制',
    real_name   VARCHAR(50)           DEFAULT NULL    COMMENT '真实姓名',
    email       VARCHAR(100)          DEFAULT NULL    COMMENT '邮箱',
    avatar      VARCHAR(255)          DEFAULT NULL    COMMENT '头像地址',
    status      TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1启用 0禁用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0未删 1已删',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_username (username),
    KEY idx_user_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE sys_user_role (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT   NOT NULL                COMMENT '用户ID',
    role_id     BIGINT   NOT NULL                COMMENT '角色ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_ur_role (role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (role_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户-角色关联表';

-- 角色-权限关联：RBAC 的核心一环。
-- 没有这张表，sys_permission 就是摆设，权限只能硬编码在代码里（那样就不是真 RBAC）。
CREATE TABLE sys_role_permission (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    role_id     BIGINT   NOT NULL                COMMENT '角色ID',
    perm_id     BIGINT   NOT NULL                COMMENT '权限ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_perm (role_id, perm_id),
    KEY idx_rp_perm (perm_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (role_id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (perm_id) REFERENCES sys_permission (perm_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色-权限关联表';

CREATE TABLE sys_operation_log (
    log_id       BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    user_id      BIGINT                DEFAULT NULL    COMMENT '操作人ID',
    username     VARCHAR(50)           DEFAULT NULL    COMMENT '操作人账号（快照，用户删除后仍可追溯）',
    operation    VARCHAR(200)          DEFAULT NULL    COMMENT '操作描述：如「审核通过文章」',
    method       VARCHAR(200)          DEFAULT NULL    COMMENT '方法签名：类名.方法名',
    request_uri  VARCHAR(300)          DEFAULT NULL    COMMENT '请求地址',
    request_ip   VARCHAR(50)           DEFAULT NULL    COMMENT '客户端IP',
    params       VARCHAR(2000)         DEFAULT NULL    COMMENT '请求参数快照',
    status       TINYINT      NOT NULL DEFAULT 1      COMMENT '结果：1成功 0失败',
    error_msg    VARCHAR(500)          DEFAULT NULL    COMMENT '异常信息',
    execute_time BIGINT                DEFAULT NULL    COMMENT '耗时（毫秒）',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (log_id),
    KEY idx_oplog_create (create_time),
    KEY idx_oplog_user (user_id),
    KEY idx_oplog_operation (operation),
    CONSTRAINT fk_oplog_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志表';


-- ============================================================================
-- 二、乙：栏目（多级树 + materialized path）
-- ============================================================================

CREATE TABLE cms_category (
    category_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '栏目ID',
    category_name VARCHAR(50)  NOT NULL                COMMENT '栏目名称',
    parent_id     BIGINT                DEFAULT NULL    COMMENT '父栏目ID；NULL 表示顶级栏目',
    cat_path      VARCHAR(255) NOT NULL DEFAULT '/'    COMMENT '物化路径：/1/5/12/，用于一条 SQL 查整棵子树',
    sort_no       INT          NOT NULL DEFAULT 0      COMMENT '同级排序号，升序',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1启用 0停用',
    description   VARCHAR(200)          DEFAULT NULL    COMMENT '栏目简介',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0未删 1已删',
    PRIMARY KEY (category_id),
    KEY idx_cat_parent (parent_id),
    KEY idx_cat_path (cat_path),
    KEY idx_cat_sort (sort_no),
    CONSTRAINT fk_cat_parent FOREIGN KEY (parent_id) REFERENCES cms_category (category_id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '栏目表（多级树）';


-- ============================================================================
-- 三、甲：文章 / 版本快照 / 评论 / 评论举报 / 敏感词
-- ============================================================================

CREATE TABLE cms_article (
    article_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文章ID',
    title        VARCHAR(200) NOT NULL                COMMENT '标题',
    summary      VARCHAR(500)          DEFAULT NULL    COMMENT '摘要',
    content      MEDIUMTEXT            DEFAULT NULL    COMMENT '正文（HTML）',
    cover_url    VARCHAR(255)          DEFAULT NULL    COMMENT '封面图地址',
    category_id  BIGINT       NOT NULL                COMMENT '所属栏目ID',
    author_id    BIGINT       NOT NULL                COMMENT '作者ID（提交人，审批回避原则的依据）',
    status       TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0草稿 1待审核 2复审中 3已发布 4已驳回 5已下线',
    is_top       TINYINT      NOT NULL DEFAULT 0      COMMENT '是否置顶：1是 0否',
    view_count   INT          NOT NULL DEFAULT 0      COMMENT '浏览量',
    version      INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    publish_time DATETIME              DEFAULT NULL    COMMENT '发布时间（审批通过时写入）',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted      TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0未删 1已删',
    PRIMARY KEY (article_id),
    KEY idx_art_category (category_id),
    KEY idx_art_author (author_id),
    KEY idx_art_status (status),
    KEY idx_art_publish (publish_time),
    KEY idx_art_create (create_time),
    CONSTRAINT fk_art_category FOREIGN KEY (category_id) REFERENCES cms_category (category_id) ON DELETE RESTRICT,
    CONSTRAINT fk_art_author FOREIGN KEY (author_id) REFERENCES sys_user (user_id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章表';

CREATE TABLE cms_article_version (
    version_id  BIGINT      NOT NULL AUTO_INCREMENT COMMENT '版本ID',
    article_id  BIGINT      NOT NULL                COMMENT '文章ID',
    version_no  INT         NOT NULL                COMMENT '版本序号，从 1 递增',
    title       VARCHAR(200) NOT NULL               COMMENT '该版本标题快照',
    summary     VARCHAR(500)         DEFAULT NULL    COMMENT '该版本摘要快照',
    content     MEDIUMTEXT           DEFAULT NULL    COMMENT '该版本正文快照（全量存储，回滚直接覆盖）',
    editor_id   BIGINT               DEFAULT NULL    COMMENT '本次编辑人',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '保存时间',
    PRIMARY KEY (version_id),
    UNIQUE KEY uk_ver_article_no (article_id, version_no),
    KEY idx_ver_article (article_id),
    CONSTRAINT fk_ver_article FOREIGN KEY (article_id) REFERENCES cms_article (article_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章版本快照表（编辑历史 / 回滚）';

CREATE TABLE cms_comment (
    comment_id  BIGINT      NOT NULL AUTO_INCREMENT COMMENT '评论ID',
    article_id  BIGINT      NOT NULL                COMMENT '所属文章ID',
    user_id     BIGINT      NOT NULL                COMMENT '评论人ID',
    parent_id   BIGINT               DEFAULT NULL    COMMENT '父评论ID；NULL 为一级评论，用于楼中楼回复',
    content     VARCHAR(1000) NOT NULL              COMMENT '评论内容（已做敏感词替换）',
    status      TINYINT     NOT NULL DEFAULT 1      COMMENT '状态：0待审 1正常 2已屏蔽',
    like_count  INT         NOT NULL DEFAULT 0      COMMENT '点赞数',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
    deleted     TINYINT     NOT NULL DEFAULT 0      COMMENT '逻辑删除：0未删 1已删',
    PRIMARY KEY (comment_id),
    KEY idx_cmt_article (article_id),
    KEY idx_cmt_user (user_id),
    KEY idx_cmt_status (status),
    KEY idx_cmt_parent (parent_id),
    CONSTRAINT fk_cmt_article FOREIGN KEY (article_id) REFERENCES cms_article (article_id) ON DELETE CASCADE,
    CONSTRAINT fk_cmt_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_cmt_parent FOREIGN KEY (parent_id) REFERENCES cms_comment (comment_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评论表';

CREATE TABLE cms_comment_report (
    report_id     BIGINT      NOT NULL AUTO_INCREMENT COMMENT '举报单ID',
    comment_id    BIGINT      NOT NULL                COMMENT '被举报评论ID',
    reporter_id   BIGINT      NOT NULL                COMMENT '举报人ID',
    reason        VARCHAR(200) NOT NULL               COMMENT '举报理由',
    status        TINYINT     NOT NULL DEFAULT 0      COMMENT '0待处理 1已处理 2已驳回',
    handle_result TINYINT              DEFAULT NULL    COMMENT '处置结果：1忽略 2屏蔽评论 3删除评论',
    handler_id    BIGINT               DEFAULT NULL    COMMENT '处理人ID（不得与举报人相同）',
    handle_remark VARCHAR(200)         DEFAULT NULL    COMMENT '处理说明',
    handle_time   DATETIME             DEFAULT NULL    COMMENT '处理时间',
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '举报时间',
    PRIMARY KEY (report_id),
    -- 一条评论同一用户只能举报一次：靠数据库唯一索引兜底，防并发重复提交
    UNIQUE KEY uk_report_comment_user (comment_id, reporter_id),
    KEY idx_rep_status (status),
    KEY idx_rep_handler (handler_id),
    CONSTRAINT fk_rep_comment FOREIGN KEY (comment_id) REFERENCES cms_comment (comment_id) ON DELETE CASCADE,
    CONSTRAINT fk_rep_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_rep_handler FOREIGN KEY (handler_id) REFERENCES sys_user (user_id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评论举报单表';

CREATE TABLE cms_sensitive_word (
    word_id     BIGINT      NOT NULL AUTO_INCREMENT COMMENT '敏感词ID',
    word        VARCHAR(50) NOT NULL                COMMENT '敏感词',
    level       TINYINT     NOT NULL DEFAULT 1      COMMENT '级别：1替换为*** 2直接拦截不让提交',
    status      TINYINT     NOT NULL DEFAULT 1      COMMENT '状态：1启用 0停用',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (word_id),
    UNIQUE KEY uk_word (word)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '敏感词表（加载进 Trie 树做 O(n) 匹配）';


-- ============================================================================
-- 四、乙：审批任务 / 审批记录 / 状态流转 / 下线申请
-- ============================================================================

CREATE TABLE cms_audit_task (
    task_id       BIGINT      NOT NULL AUTO_INCREMENT COMMENT '任务ID',
    article_id    BIGINT      NOT NULL                COMMENT '文章ID',
    node_code     VARCHAR(20) NOT NULL                COMMENT '审批节点：EDITOR栏目编辑初审 / CHIEF总编终审',
    assignee_role VARCHAR(50) NOT NULL                COMMENT '处理角色编码：EDITOR / CHIEF',
    assignee_id   BIGINT               DEFAULT NULL    COMMENT '具体处理人；NULL 表示该角色下所有人可见',
    status        TINYINT     NOT NULL DEFAULT 0      COMMENT '0待办 1已办 2作废（被驳回后作废）',
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '任务生成时间',
    finish_time   DATETIME             DEFAULT NULL    COMMENT '处理完成时间',
    PRIMARY KEY (task_id),
    KEY idx_task_article (article_id),
    KEY idx_task_pending (assignee_role, status),
    KEY idx_task_assignee (assignee_id),
    CONSTRAINT fk_task_article FOREIGN KEY (article_id) REFERENCES cms_article (article_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批任务表（待办驱动）';

CREATE TABLE cms_audit_record (
    record_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    task_id     BIGINT       NOT NULL                COMMENT '对应任务ID',
    article_id  BIGINT       NOT NULL                COMMENT '文章ID（冗余，便于按文章查全部审批历史）',
    auditor_id  BIGINT       NOT NULL                COMMENT '审核人ID',
    result      TINYINT      NOT NULL                COMMENT '结论：1通过 2驳回',
    opinion     VARCHAR(500)          DEFAULT NULL    COMMENT '审核意见',
    cost_time   BIGINT                DEFAULT NULL    COMMENT '从任务生成到处理的耗时（毫秒），用于统计审批效率',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
    PRIMARY KEY (record_id),
    KEY idx_rec_task (task_id),
    KEY idx_rec_article (article_id),
    KEY idx_rec_auditor (auditor_id),
    CONSTRAINT fk_rec_task FOREIGN KEY (task_id) REFERENCES cms_audit_task (task_id) ON DELETE CASCADE,
    CONSTRAINT fk_rec_article FOREIGN KEY (article_id) REFERENCES cms_article (article_id) ON DELETE CASCADE,
    CONSTRAINT fk_rec_auditor FOREIGN KEY (auditor_id) REFERENCES sys_user (user_id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审批记录表（审核意见）';

CREATE TABLE cms_article_flow (
    flow_id       BIGINT      NOT NULL AUTO_INCREMENT COMMENT '轨迹ID',
    article_id    BIGINT      NOT NULL                COMMENT '文章ID',
    from_status   TINYINT              DEFAULT NULL    COMMENT '变更前状态；NULL 表示首次创建',
    to_status     TINYINT     NOT NULL                COMMENT '变更后状态',
    operator_id   BIGINT               DEFAULT NULL    COMMENT '操作人ID',
    operator_name VARCHAR(50)          DEFAULT NULL    COMMENT '操作人账号快照',
    remark        VARCHAR(200)         DEFAULT NULL    COMMENT '备注：如「总编终审通过」',
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
    PRIMARY KEY (flow_id),
    KEY idx_flow_article (article_id),
    CONSTRAINT fk_flow_article FOREIGN KEY (article_id) REFERENCES cms_article (article_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章状态流转轨迹表';

CREATE TABLE cms_offline_apply (
    apply_id        BIGINT       NOT NULL AUTO_INCREMENT COMMENT '下线申请ID',
    article_id      BIGINT       NOT NULL                COMMENT '文章ID',
    applicant_id    BIGINT       NOT NULL                COMMENT '申请人ID',
    reason          VARCHAR(200) NOT NULL                COMMENT '下线理由',
    status          TINYINT      NOT NULL DEFAULT 0      COMMENT '0待审批 1已通过 2已驳回',
    approver_id     BIGINT                DEFAULT NULL    COMMENT '审批人ID（不得与申请人相同）',
    approve_opinion VARCHAR(200)          DEFAULT NULL    COMMENT '审批意见',
    approve_time    DATETIME              DEFAULT NULL    COMMENT '审批时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    PRIMARY KEY (apply_id),
    KEY idx_off_article (article_id),
    KEY idx_off_status (status),
    CONSTRAINT fk_off_article FOREIGN KEY (article_id) REFERENCES cms_article (article_id) ON DELETE CASCADE,
    CONSTRAINT fk_off_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user (user_id) ON DELETE RESTRICT,
    CONSTRAINT fk_off_approver FOREIGN KEY (approver_id) REFERENCES sys_user (user_id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章下线申请表（已发布内容的反向流程）';


-- ============================================================================
-- 五、丙：附件 / 下载日志 / 下载授权 / 标签 / 文章标签
-- ============================================================================

CREATE TABLE cms_attachment (
    attachment_id  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '附件ID',
    origin_name    VARCHAR(255) NOT NULL                COMMENT '用户上传时的原始文件名（仅存库，不用于拼路径）',
    store_name     VARCHAR(100) NOT NULL                COMMENT '磁盘存储名：UUID + 扩展名',
    file_path      VARCHAR(500) NOT NULL                COMMENT '相对路径：用户名/yyyy/MM/存储名',
    ext            VARCHAR(20)  NOT NULL                COMMENT '扩展名（小写，不含点）',
    file_size      BIGINT       NOT NULL                COMMENT '文件大小（字节）',
    content_type   VARCHAR(100)          DEFAULT NULL    COMMENT 'MIME 类型',
    md5            CHAR(32)              DEFAULT NULL    COMMENT '文件 MD5，用于秒传去重',
    secret_level   TINYINT      NOT NULL DEFAULT 0      COMMENT '密级：0公开 1内部（登录可下） 2机密（需授权）',
    uploader_id    BIGINT       NOT NULL                COMMENT '上传人ID',
    article_id     BIGINT                DEFAULT NULL    COMMENT '关联文章ID；NULL 为未归档的临时附件',
    download_count INT          NOT NULL DEFAULT 0      COMMENT '下载次数',
    status         TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1正常 0已冻结（冻结后不可下载）',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    deleted        TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0未删 1已删',
    PRIMARY KEY (attachment_id),
    KEY idx_att_md5 (md5),
    KEY idx_att_uploader (uploader_id),
    KEY idx_att_article (article_id),
    KEY idx_att_secret (secret_level),
    CONSTRAINT fk_att_uploader FOREIGN KEY (uploader_id) REFERENCES sys_user (user_id) ON DELETE RESTRICT,
    CONSTRAINT fk_att_article FOREIGN KEY (article_id) REFERENCES cms_article (article_id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '附件元信息表（磁盘存文件，数据库存元数据）';

CREATE TABLE cms_download_log (
    log_id        BIGINT      NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    attachment_id BIGINT      NOT NULL                COMMENT '附件ID',
    user_id       BIGINT      NOT NULL                COMMENT '下载人ID',
    origin_name   VARCHAR(255)         DEFAULT NULL    COMMENT '下载时的文件名快照',
    download_mode VARCHAR(20) NOT NULL DEFAULT 'SINGLE' COMMENT '下载方式：SINGLE单文件 / BATCH批量',
    client_ip     VARCHAR(50)          DEFAULT NULL    COMMENT '客户端IP',
    log_date      DATE        NOT NULL                COMMENT '下载日期（用于按天去重计数）',
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下载时间',
    PRIMARY KEY (log_id),
    -- 同一天同一人对同一附件只记一条：既防刷下载量，也保证记录不膨胀
    UNIQUE KEY uk_dl_user_att_date (attachment_id, user_id, log_date),
    KEY idx_dl_attachment (attachment_id),
    KEY idx_dl_user (user_id),
    CONSTRAINT fk_dl_attachment FOREIGN KEY (attachment_id) REFERENCES cms_attachment (attachment_id) ON DELETE CASCADE,
    CONSTRAINT fk_dl_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '附件下载日志表';

CREATE TABLE cms_download_apply (
    apply_id      BIGINT      NOT NULL AUTO_INCREMENT COMMENT '下载授权申请ID',
    attachment_id BIGINT      NOT NULL                COMMENT '附件ID（仅密级=2 机密需要申请）',
    applicant_id  BIGINT      NOT NULL                COMMENT '申请人ID',
    reason        VARCHAR(200) NOT NULL               COMMENT '申请理由',
    status        TINYINT     NOT NULL DEFAULT 0      COMMENT '0待审批 1已通过 2已驳回 3已过期',
    approver_id   BIGINT               DEFAULT NULL    COMMENT '审批人ID（不得与申请人相同）',
    expire_time   DATETIME             DEFAULT NULL    COMMENT '授权失效时间：通过时 = 当前时间 + 30 分钟',
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    PRIMARY KEY (apply_id),
    KEY idx_dla_attachment (attachment_id),
    KEY idx_dla_status (status),
    KEY idx_dla_applicant (applicant_id),
    CONSTRAINT fk_dla_attachment FOREIGN KEY (attachment_id) REFERENCES cms_attachment (attachment_id) ON DELETE CASCADE,
    CONSTRAINT fk_dla_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user (user_id) ON DELETE RESTRICT,
    CONSTRAINT fk_dla_approver FOREIGN KEY (approver_id) REFERENCES sys_user (user_id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '机密附件下载授权申请单';

CREATE TABLE cms_tag (
    tag_id      BIGINT      NOT NULL AUTO_INCREMENT COMMENT '标签ID',
    tag_name    VARCHAR(30) NOT NULL                COMMENT '标签名',
    tag_color   VARCHAR(20)          DEFAULT '#0d6efd' COMMENT '标签颜色（前端标签云/徽标用）',
    use_count   INT         NOT NULL DEFAULT 0      COMMENT '被引用次数（标签云权重）',
    status      TINYINT     NOT NULL DEFAULT 1      COMMENT '状态：1启用 0停用',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (tag_id),
    UNIQUE KEY uk_tag_name (tag_name),
    KEY idx_tag_use (use_count)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '标签表';

CREATE TABLE cms_article_tag (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    article_id  BIGINT   NOT NULL                COMMENT '文章ID',
    tag_id      BIGINT   NOT NULL                COMMENT '标签ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '打标时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_article_tag (article_id, tag_id),
    KEY idx_at_tag (tag_id),
    CONSTRAINT fk_at_article FOREIGN KEY (article_id) REFERENCES cms_article (article_id) ON DELETE CASCADE,
    CONSTRAINT fk_at_tag FOREIGN KEY (tag_id) REFERENCES cms_tag (tag_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章-标签关联表（多对多）';
