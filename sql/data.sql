-- ============================================================================
-- 校园资讯内容管理系统 · 初始化数据
-- 执行前请先执行 schema.sql
--
-- 测试账号（密码统一为 123456，数据库里存的是 SHA-256(盐+密码)，不是明文）
--   admin    / 123456   超级管理员 ADMIN    全部权限
--   editor1  / 123456   栏目编辑   EDITOR   文章初审、栏目维护
--   chief1   / 123456   总编       CHIEF    终审、下线审批
--   zhangsan / 123456   普通用户   USER     投稿、评论、举报
-- ============================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 角色
-- ---------------------------------------------------------------------------
INSERT INTO sys_role (role_id, role_name, role_code, description) VALUES
(1, '超级管理员', 'ADMIN',  '拥有全部权限，可管理用户与角色'),
(2, '栏目编辑',   'EDITOR', '负责栏目维护与文章初审'),
(3, '总编',       'CHIEF',  '负责文章终审与下线审批'),
(4, '普通用户',   'USER',   '可投稿、评论、举报，无管理权限');

-- ---------------------------------------------------------------------------
-- 2. 权限（细粒度权限码，与 @RequirePermission 的 value 一一对应）
-- ---------------------------------------------------------------------------
INSERT INTO sys_permission (perm_id, perm_name, perm_code, perm_type) VALUES
(1,  '用户管理',     'user:manage',       'MENU'),
(2,  '角色分配',     'user:assign',       'BUTTON'),
(3,  '日志查看',     'log:view',          'MENU'),
(4,  '栏目新增',     'category:add',      'BUTTON'),
(5,  '栏目修改',     'category:edit',     'BUTTON'),
(6,  '栏目删除',     'category:delete',   'BUTTON'),
(7,  '文章新增',     'article:add',       'BUTTON'),
(8,  '文章修改',     'article:edit',      'BUTTON'),
(9,  '文章删除',     'article:delete',    'BUTTON'),
(10, '文章初审',     'article:audit',     'BUTTON'),
(11, '文章终审',     'article:finalAudit','BUTTON'),
(12, '文章下线',     'article:offline',   'BUTTON'),
(13, '评论管理',     'comment:manage',    'BUTTON'),
(14, '举报处置',     'report:handle',     'BUTTON'),
(15, '附件上传',     'attachment:upload', 'BUTTON'),
(16, '附件下载授权', 'attachment:approve','BUTTON'),
(17, '标签管理',     'tag:manage',        'BUTTON'),
(18, '统计数据',     'stat:view',         'MENU'),
(19, '文章提交审核', 'article:submit',    'BUTTON');

-- ---------------------------------------------------------------------------
-- 3. 用户（password = SHA-256(salt + 明文)，salt 每人独立）
-- ---------------------------------------------------------------------------
INSERT INTO sys_user (user_id, username, password, salt, real_name, email, status) VALUES
(1, 'admin',
 'd3b263c37ff80c390127d80f32e81335dcaa5bdc551b1e8eddc5da14bbfbc611',
 '8f3a2b9c4d5e6a71', '系统管理员', 'admin@campus.edu.cn', 1),
(2, 'editor1',
 '9a81c8c8c1413414514a2a8c5946aa86eeaa7915ebf68f787387763f4724c2fc',
 'e1f2a3b4c5d6e7f8', '李编辑',     'editor1@campus.edu.cn', 1),
(3, 'chief1',
 '41ac7bb5950bd9732129dc7f3211fcab0701e84e3a803ea9d28acc8b591a6240',
 '1a2b3c4d5e6f7a8b', '王总编',     'chief1@campus.edu.cn', 1),
(4, 'zhangsan',
 '7c69924bd1845ff815b1b37ddb46b5204c110312c2953d1c09d2f39e01e2a681',
 '9a8b7c6d5e4f3a2b', '张三',       'zhangsan@campus.edu.cn', 1);

-- ---------------------------------------------------------------------------
-- 4. 用户-角色（真 RBAC：一个用户可挂多个角色）
-- ---------------------------------------------------------------------------
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1),
(2, 2),
(3, 3),
(4, 4);

-- ---------------------------------------------------------------------------
-- 4.1 角色-权限（真 RBAC：权限全部查库，代码里没有硬编码的角色判断）
--     ADMIN 用 INSERT...SELECT 一次性拿到全部权限：以后新增权限只需重跑这句，
--     不需要去切面里写 if ("ADMIN".equals(role)) 的特殊分支。
-- ---------------------------------------------------------------------------
INSERT INTO sys_role_permission (role_id, perm_id)
SELECT 1, perm_id FROM sys_permission;

INSERT INTO sys_role_permission (role_id, perm_id) VALUES
-- EDITOR：栏目维护 + 文章新增修改 + 初审 + 附件上传 + 标签 + 看统计
(2, 4), (2, 5), (2, 7), (2, 8), (2, 10), (2, 15), (2, 17), (2, 18), (2, 19),
-- CHIEF：终审 + 下线 + 评论管理 + 举报处置 + 附件上传 + 看统计
(3, 10), (3, 11), (3, 12), (3, 13), (3, 14), (3, 15), (3, 18), (3, 19),
-- USER：投稿 + 编辑自己的稿子 + 提交审核 + 上传附件
-- 注意：article:edit 在这里只是「功能权限」，能不能改某篇文章由 Service 的
-- 数据权限校验决定（只能改自己写的，有 article:audit 的编辑/总编除外）
(4, 7), (4, 8), (4, 15), (4, 19);

-- ---------------------------------------------------------------------------
-- 5. 栏目（多级树，cat_path 为物化路径，用于一条 SQL 查整棵子树）
--    层级示例：校园新闻(1) → 计算机学院(7)；竞赛资讯(5) → 蓝桥杯(11) → 省赛(13)
-- ---------------------------------------------------------------------------
INSERT INTO cms_category (category_id, category_name, parent_id, cat_path, sort_no, status, description) VALUES
(1,  '校园新闻',   NULL, '/1/',         10, 1, '学校层面的新闻动态'),
(2,  '学院通知',   NULL, '/2/',         20, 1, '各学院发布的正式通知'),
(3,  '社团活动',   NULL, '/3/',         30, 1, '社团活动预告与回顾'),
(4,  '学术讲座',   NULL, '/4/',         40, 1, '校内外学术报告'),
(5,  '竞赛资讯',   NULL, '/5/',         50, 1, '学科竞赛相关资讯'),
(6,  '招生就业',   NULL, '/6/',         60, 1, '招生与就业信息'),
(7,  '计算机学院', 1,    '/1/7/',       10, 1, '校园新闻下的学院子栏目'),
(8,  '文学院',     1,    '/1/8/',       20, 1, '校园新闻下的学院子栏目'),
(9,  '科技创新',   3,    '/3/9/',       10, 1, '科技类社团活动'),
(10, '文艺演出',   3,    '/3/10/',      20, 1, '文艺类社团活动'),
(11, '蓝桥杯',     5,    '/5/11/',      10, 1, '蓝桥杯竞赛专栏（三级）'),
(12, '数学建模',   5,    '/5/12/',      20, 1, '数学建模竞赛专栏（三级）'),
(13, '省赛专区',   11,   '/5/11/13/',   10, 1, '蓝桥杯省赛（四级，验证无限层级）');

-- ---------------------------------------------------------------------------
-- 6. 标签
-- ---------------------------------------------------------------------------
INSERT INTO cms_tag (tag_id, tag_name, tag_color, use_count, status) VALUES
(1, '校园生活', '#198754', 3, 1),
(2, '科技创新', '#0d6efd', 2, 1),
(3, '竞赛',     '#dc3545', 2, 1),
(4, '讲座',     '#fd7e14', 1, 1),
(5, '社团',     '#6f42c1', 2, 1);

-- ---------------------------------------------------------------------------
-- 7. 文章（覆盖全部 6 种状态，便于演示状态机与审批流）
--    status: 0草稿 1待审核 2复审中 3已发布 4已驳回 5已下线
-- ---------------------------------------------------------------------------
INSERT INTO cms_article
(article_id, title, summary, content, category_id, author_id, status, is_top, view_count, version, publish_time, create_time) VALUES
(1, '我校在2026年大学生程序设计竞赛中获佳绩',
 '计算机学院代表队在全国总决赛中获得金奖两项。',
 '<p>近日，2026年大学生程序设计竞赛全国总决赛落下帷幕。我校计算机学院派出的两支代表队经过五小时现场角逐，分别斩获金奖和银奖，其中“求真队”以八题全解的成绩位列全国第九。</p><p>本次比赛共有来自全国三百余所高校的一千二百余支队伍参赛，赛题覆盖图论、动态规划、计算几何等方向，对选手的算法设计与代码实现能力提出了很高要求。</p><p>据指导教师介绍，两支队伍从去年十月开始集训，每周进行两次模拟赛，累计完成各类题库训练两千余题。寒假期间，队员还自发组织了为期三周的线上集训。</p><p>计算机学院相关负责人表示，学院将继续完善竞赛培养体系，为低年级学生开设算法基础选修课，并建设常设训练机房，让更多同学有机会参与高水平学科竞赛。</p>',
 7, 4, 3, 1, 1286, 2, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),

(2, '关于2026年秋季学期教学安排的通知',
 '请各学院按新的教学日历执行。',
 '<p>各学院、各部门：根据学校统一安排，2026年秋季学期将于9月1日正式开课，请各单位提前做好教学准备工作。</p><p>本学期继续实行两学期制，教学周共计十八周。其中第一至十六周为课堂教学，第十七周为复习周，第十八周为期末考试周。</p><p>各学院须于8月25日前完成课表编排与教室分配，并将任课教师名单报教务处备案。跨学院开设的公共课由开课学院统一协调。</p><p>新生报到时间为8月30日至31日，9月1日至9月7日为新生入学教育周，9月8日起正式上课。请各学院提前安排好新生接待与专业介绍工作。</p><p>如在执行过程中遇到问题，请及时与教务处教学运行科联系。</p>',
 2, 4, 3, 0, 860, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),

(3, '计算机学院举办人工智能前沿技术讲座',
 '邀请中科院自动化所研究员主讲。',
 '<p>应计算机学院邀请，中国科学院自动化研究所研究员将于本周五下午两点在图书馆报告厅作题为《大模型时代的智能体技术》的学术报告。</p><p>报告将围绕大语言模型的能力边界、多智能体协作机制以及智能体在垂直行业的落地路径展开，并结合团队近期的研究成果进行案例分析。</p><p>本次讲座面向全校师生开放，无需报名。座位有限，请提前十五分钟入场。讲座结束后设有三十分钟的提问与交流环节。</p><p>计算机学院表示，此类学术活动将常态化开展，每月至少举办一场，以拓宽学生的学术视野。</p>',
 7, 4, 1, 0, 0, 0, NULL, DATE_SUB(NOW(), INTERVAL 6 HOUR)),

(4, '科技创新协会举办年度成果展',
 '展示学生自主研发的12件作品。',
 '<p>科技创新协会年度成果展于本周在大学生活动中心一楼展厅开幕，共展出学生自主研发的十二件作品。</p><p>展品涵盖智能小车、语音助手、校园二手交易平台、基于视觉的垃圾分类装置等方向，其中三件作品已在省级竞赛中获奖。</p><p>展览期间，各项目团队将在现场进行功能演示，并与参观同学交流开发过程中遇到的技术难题与解决方案。</p><p>协会负责人介绍，本次展览将持续五天，欢迎对硬件开发、嵌入式系统感兴趣的同学前往参观，现场可登记加入项目组。</p>',
 9, 4, 2, 0, 0, 0, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),

(5, '校园文化艺术节节目单公布',
 '包含歌舞、话剧、乐器演奏等28个节目。',
 '<p>2026年校园文化艺术节将于下周三晚七点在大礼堂开幕。本届艺术节共收到各学院报送节目六十余个，经两轮筛选，最终确定二十八个节目入选正式演出。</p><p>节目类型包括合唱、独唱、民族舞、现代舞、话剧、器乐演奏、相声等，其中原创节目占比接近四成。</p><p>演出分为上下半场，中场休息十五分钟。入场券将于本周五中午在大学生活动中心发放，每人限领两张。</p><p>主办方提醒，演出期间请勿使用闪光灯拍照，服从现场工作人员引导，共同维护演出秩序。</p>',
 10, 4, 4, 0, 0, 1, NULL, DATE_SUB(NOW(), INTERVAL 4 DAY)),

(6, '2026年研究生招生简章发布',
 '含各专业招生人数与考试科目。',
 '<p>2026年我校计划招收硕士研究生一千二百名，其中学术学位六百名、专业学位六百名，涵盖二十六个一级学科。</p><p>招生简章已在研究生院网站公布，内容包括各专业研究方向、招生人数、初试科目、参考书目以及复试办法，请考生以官网发布的最新版本为准。</p><p>网上报名时间为10月5日至10月25日，逾期不再补报。初试时间以教育部统一安排为准，复试预计在次年三月下旬进行。</p><p>研究生院提醒，考生在报名前应仔细阅读报考条件，特别是部分专业对本科专业背景与工作年限的限制要求。</p><p>咨询电话与各学院联系方式详见简章附件。</p>',
 6, 4, 5, 0, 432, 1, DATE_SUB(NOW(), INTERVAL 20 DAY), DATE_SUB(NOW(), INTERVAL 25 DAY)),

(7, '（草稿）社团招新活动方案',
 '待补充活动细节。',
 '<p>本次活动由学生社团联合会统一组织，计划于开学第二周在中心广场设摊招新，预计参与社团四十余个。</p><p>活动时间待定，场地待定，需与后勤部门确认后补充。</p><p>待补充：摊位分配规则、宣传物料清单、现场安全预案。</p>',
 3, 4, 0, 0, 0, 0, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),

(8, '图书馆新增电子资源数据库',
 '新增 IEEE、ACM 两个全文数据库。',
 '<p>即日起，图书馆正式开通 IEEE 与 ACM 两个全文数据库的访问权限，全校师生可通过校园网直接访问。</p><p>IEEE 数据库收录电气电子、通信、计算机等领域的期刊与会议论文，ACM 数据库则以计算机科学会议文献见长，两者与我校工科专业的教学科研需求高度契合。</p><p>校外访问需先登录图书馆统一认证平台，再通过数据库导航页进入，具体操作说明见图书馆主页“电子资源”栏目。</p><p>图书馆将于下月举办两场数据库使用培训，重点讲解检索技巧与文献管理工具的配合使用。</p>',
 4, 2, 3, 0, 645, 1, DATE_SUB(NOW(), INTERVAL 8 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY)),

(9, '蓝桥杯校内选拔赛报名启动',
 '即日起至本月20日报名。',
 '<p>第十七届蓝桥杯全国软件和信息技术专业人才大赛校内选拔赛即日起开始报名，报名截止时间为本月二十日。</p><p>本次选拔赛设软件、电子两个赛道，软件赛道分为 Java、C/C++、Python 三个组别，参赛选手可任选其一。</p><p>校内选拔采用线上机考形式，时长四小时，题目类型与省赛保持一致。成绩优异者将代表学校参加省赛。</p><p>请有意参赛的同学登录竞赛系统提交报名信息，并加入选拔赛通知群，后续考场安排将在群内发布。</p>',
 11, 4, 3, 0, 1520, 1, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 7 DAY)),

(10, '数学建模协会获全国一等奖',
 '参赛队提交的论文被评为一等奖。',
 '<p>2026年全国大学生数学建模竞赛成绩日前公布，我校代表队提交的论文《城市共享单车调度优化模型》被评为一等奖。</p><p>该论文针对早晚高峰单车供需失衡问题，建立了基于时空聚类的需求预测模型，并设计了带时间窗的车辆调度算法。</p><p>参赛队由三名同学组成，从暑期开始准备，历时三个月完成选题、建模、求解与论文撰写。指导教师表示，队伍在数据处理与模型验证上投入了大量精力。</p><p>数学建模协会将在本学期组织系列培训，面向零基础同学开设入门课程。</p>',
 12, 4, 3, 0, 980, 1, DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 14 DAY)),

(11, '文学院举办古典诗词朗诵会',
 '三十余名同学登台朗诵。',
 '<p>文学院古典诗词朗诵会日前在学院报告厅举行，三十余名同学登台朗诵，现场座无虚席。</p><p>朗诵篇目从《诗经》一直延伸到近现代诗词，既有独诵，也有双人对诵与配乐群诵，部分同学还使用方言演绎了地方民歌。</p><p>评委老师从吐字归音、情感表达、作品理解三个维度进行点评，并现场示范了《春江花月夜》的诵读处理。</p><p>学院表示，朗诵会将作为传统文化月的固定活动每年举办。</p>',
 8, 2, 3, 0, 320, 1, DATE_SUB(NOW(), INTERVAL 15 DAY), DATE_SUB(NOW(), INTERVAL 16 DAY)),

(12, '就业指导中心举办简历门诊',
 '一对一修改简历，需提前预约。',
 '<p>为帮助学生提升求职竞争力，就业指导中心自本周起开设“简历门诊”，为同学们提供一对一简历修改服务。</p><p>活动时间为每周三下午两点至五点，地点在就业指导中心一楼咨询室，每位同学咨询时长约二十分钟。</p><p>指导老师将针对岗位匹配度、项目经历描述、排版规范等方面提出修改建议，并现场演示如何用数据量化工作成果。</p><p>因场地有限，需提前在就业信息网预约，每周开放二十个名额。</p>',
 6, 4, 3, 0, 210, 1, DATE_SUB(NOW(), INTERVAL 18 DAY), DATE_SUB(NOW(), INTERVAL 19 DAY));
-- ---------------------------------------------------------------------------
-- 8. 文章版本快照（文章 1 有两版历史，演示回滚）
-- ---------------------------------------------------------------------------
INSERT INTO cms_article_version (article_id, version_no, title, summary, content, editor_id, create_time) VALUES
(1, 1, '我校在程序设计竞赛中获奖（初稿）', '计算机学院代表队获奖。',
 '<p>我校代表队获奖。</p>', 4, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(1, 2, '我校在2026年大学生程序设计竞赛中获佳绩（修订）', '计算机学院代表队在全国总决赛中获得金奖两项。',
 '<p>近日，比赛落下帷幕，我校获金奖两项。</p>', 4, DATE_SUB(NOW(), INTERVAL 4 DAY));

-- ---------------------------------------------------------------------------
-- 9. 文章-标签
-- ---------------------------------------------------------------------------
INSERT INTO cms_article_tag (article_id, tag_id) VALUES
(1, 1), (1, 3),
(2, 1),
(3, 4),
(4, 2), (4, 5),
(9, 3), (9, 2),
(10, 3),
(11, 5), (11, 1);

-- ---------------------------------------------------------------------------
-- 10. 评论 + 举报单
-- ---------------------------------------------------------------------------
INSERT INTO cms_comment (comment_id, article_id, user_id, parent_id, content, status, like_count, create_time) VALUES
(1, 1, 2, NULL, '恭喜学弟学妹们！', 1, 12, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 1, 4, NULL, '太厉害了，明年我也要参加。', 1, 5, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 1, 2, 1, '谢谢老师！', 1, 2, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(4, 2, 4, NULL, '请问具体开学日期是哪天？', 1, 0, DATE_SUB(NOW(), INTERVAL 20 HOUR)),
(5, 9, 2, NULL, '这个比赛含金量很高，建议大家都去试试。', 1, 8, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(6, 9, 4, NULL, '报名链接打不开啊，是不是有问题。', 2, 0, DATE_SUB(NOW(), INTERVAL 2 DAY));

INSERT INTO cms_comment_report (report_id, comment_id, reporter_id, reason, status, handle_result, handler_id, handle_remark, handle_time, create_time) VALUES
(1, 6, 4, '内容与事实不符，报名链接正常', 1, 2, 1, '经核实评论内容不实，已屏蔽', DATE_SUB(NOW(), INTERVAL 30 HOUR), DATE_SUB(NOW(), INTERVAL 40 HOUR)),
(2, 6, 2, '广告/无关内容', 0, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 5 HOUR));

-- ---------------------------------------------------------------------------
-- 11. 敏感词（启动时加载进 Trie 树）
-- ---------------------------------------------------------------------------
INSERT INTO cms_sensitive_word (word, level, status) VALUES
('垃圾',     1, 1),
('傻逼',     1, 1),
('代考',     2, 1),
('兼职刷单', 2, 1),
('外挂',     1, 1);

-- ---------------------------------------------------------------------------
-- 12. 审批任务 / 审批记录 / 状态轨迹
--     文章 3：待审核，正在等 EDITOR 初审
--     文章 4：已过初审，正在等 CHIEF 终审
-- ---------------------------------------------------------------------------
INSERT INTO cms_audit_task (task_id, article_id, node_code, assignee_role, assignee_id, status, create_time, finish_time) VALUES
(1, 3, 'EDITOR', 'EDITOR', NULL, 0, DATE_SUB(NOW(), INTERVAL 6 HOUR), NULL),
(2, 4, 'EDITOR', 'EDITOR', 2,    1, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 4, 'CHIEF',  'CHIEF',  NULL, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL),
(4, 5, 'EDITOR', 'EDITOR', 2,    1, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(5, 1, 'EDITOR', 'EDITOR', 2,    1, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(6, 1, 'CHIEF',  'CHIEF',  3,    1, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY));

INSERT INTO cms_audit_record (record_id, task_id, article_id, auditor_id, result, opinion, cost_time, create_time) VALUES
(1, 2, 4, 2, 1, '内容真实，格式规范，同意进入终审', 3600000, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 4, 5, 2, 2, '节目单尚未最终确定，请补充完整后再提交', 7200000, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 5, 1, 2, 1, '初审通过', 1800000, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(4, 6, 1, 3, 1, '终审通过，同意发布', 2400000, DATE_SUB(NOW(), INTERVAL 4 DAY));

INSERT INTO cms_article_flow (article_id, from_status, to_status, operator_id, operator_name, remark, create_time) VALUES
(1, NULL, 0, 4, 'zhangsan', '创建文章', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(1, 0, 1, 4, 'zhangsan', '提交初审', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(1, 1, 2, 2, 'editor1',  '初审通过，转终审', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(1, 2, 3, 3, 'chief1',   '终审通过，发布', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(3, NULL, 0, 4, 'zhangsan', '创建文章', DATE_SUB(NOW(), INTERVAL 7 HOUR)),
(3, 0, 1, 4, 'zhangsan', '提交审核', DATE_SUB(NOW(), INTERVAL 6 HOUR)),
(4, 0, 1, 4, 'zhangsan', '提交审核', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 1, 2, 2, 'editor1',  '初审通过，转终审', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 1, 4, 2, 'editor1',  '审核驳回：内容不完整', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(6, 3, 5, 3, 'chief1',   '按学院要求下线', DATE_SUB(NOW(), INTERVAL 5 DAY));

-- ---------------------------------------------------------------------------
-- 13. 下线申请（文章 10 有一条待审批的单子）
-- ---------------------------------------------------------------------------
INSERT INTO cms_offline_apply (apply_id, article_id, applicant_id, reason, status, approver_id, approve_opinion, approve_time, create_time) VALUES
(1, 10, 4, '文中获奖名单有误，需更正后重新发布', 0, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(2, 6,  3, '招生简章已过期',                     1, 1,    '同意下线', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY));

-- ---------------------------------------------------------------------------
-- 14. 附件（覆盖 3 种密级，md5 用于秒传演示）
-- ---------------------------------------------------------------------------
INSERT INTO cms_attachment
(attachment_id, origin_name, store_name, file_path, ext, file_size, content_type, md5, secret_level, uploader_id, article_id, download_count, status, create_time) VALUES
(1, '2026年研究生招生简章.pdf',
 'a1b2c3d4e5f60718293a4b5c6d7e8f90.pdf',
 'zhangsan/2026/11/a1b2c3d4e5f60718293a4b5c6d7e8f90.pdf',
 'pdf', 2457600, 'application/pdf',
 '5d41402abc4b2a76b9719d911017c592', 0, 4, 6, 37, 1, DATE_SUB(NOW(), INTERVAL 25 DAY)),
(2, '程序设计竞赛参赛名单.xlsx',
 'b2c3d4e5f60718293a4b5c6d7e8f9012.xlsx',
 'zhangsan/2026/11/b2c3d4e5f60718293a4b5c6d7e8f9012.xlsx',
 'xlsx', 184320, 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
 '7d793037a0760186574b0282f2f435e7', 1, 4, 1, 12, 1, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, '线下评审专家联系方式.docx',
 'c3d4e5f60718293a4b5c6d7e8f901234.docx',
 'chief1/2026/11/c3d4e5f60718293a4b5c6d7e8f901234.docx',
 'docx', 57344, 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
 '9e107d9d372bb6826bd81d3542a419d6', 2, 3, 10, 3, 1, DATE_SUB(NOW(), INTERVAL 14 DAY)),
(4, '竞赛现场照片.jpg',
 'd4e5f60718293a4b5c6d7e8f90123456.jpg',
 'zhangsan/2026/11/d4e5f60718293a4b5c6d7e8f90123456.jpg',
 'jpg', 1258291, 'image/jpeg',
 'd41d8cd98f00b204e9800998ecf8427e', 0, 4, 9, 56, 1, DATE_SUB(NOW(), INTERVAL 6 DAY));

-- ---------------------------------------------------------------------------
-- 15. 下载日志（log_date 参与唯一索引，实现按天去重计数）
-- ---------------------------------------------------------------------------
INSERT INTO cms_download_log (attachment_id, user_id, origin_name, download_mode, client_ip, log_date, create_time) VALUES
(1, 2, '2026年研究生招生简章.pdf', 'SINGLE', '192.168.1.21', CURDATE(), DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(1, 3, '2026年研究生招生简章.pdf', 'SINGLE', '192.168.1.35', CURDATE(), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(2, 3, '程序设计竞赛参赛名单.xlsx', 'SINGLE', '192.168.1.35', DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(4, 2, '竞赛现场照片.jpg',         'SINGLE', '192.168.1.21', DATE_SUB(CURDATE(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY));

-- ---------------------------------------------------------------------------
-- 16. 操作日志（AOP 自动写入，这里是预置的演示数据）
-- ---------------------------------------------------------------------------
INSERT INTO sys_operation_log (user_id, username, operation, method, request_uri, request_ip, params, status, error_msg, execute_time, create_time) VALUES
(4, 'zhangsan', '用户登录',     'UserController.login',        '/api/user/login',        '192.168.1.21', '{"username":"zhangsan"}', 1, NULL, 45,   DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(4, 'zhangsan', '提交审核',     'ArticleController.submit',    '/api/articles/3/submit', '192.168.1.21', '{"articleId":3}',         1, NULL, 128,  DATE_SUB(NOW(), INTERVAL 6 HOUR)),
(2, 'editor1',  '用户登录',     'UserController.login',        '/api/user/login',        '192.168.1.22', '{"username":"editor1"}',  1, NULL, 38,   DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(2, 'editor1',  '查询待办任务', 'AuditController.myTasks',     '/api/audit/tasks',       '192.168.1.22', '{}',                      1, NULL, 12,   DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(3, 'chief1',   '用户登录',     'UserController.login',        '/api/user/login',        '192.168.1.23', '{"username":"chief1"}',   1, NULL, 41,   DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 'editor1',  '初审通过',     'AuditController.approve',     '/api/audit/2/approve',   '192.168.1.22', '{"taskId":2,"result":1}', 1, NULL, 236,  DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 'editor1',  '初审驳回',     'AuditController.reject',      '/api/audit/4/reject',    '192.168.1.22', '{"taskId":4,"result":2}', 1, NULL, 189,  DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1, 'admin',    '分配角色',     'UserController.assignRole',   '/api/user/role',         '127.0.0.1',    '{"userId":4,"roleId":4}', 1, NULL, 67,   DATE_SUB(NOW(), INTERVAL 7 DAY)),
(4, 'zhangsan', '下载附件',     'AttachmentController.download','/api/attachments/1/download','192.168.1.21','{"id":1}',             1, NULL, 312,  DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(4, 'zhangsan', '下载机密附件被拒', 'AttachmentController.download','/api/attachments/3/download','192.168.1.21',NULL,                0, '该附件为机密级，需申请下载授权', 25, DATE_SUB(NOW(), INTERVAL 2 HOUR));

-- ---------------------------------------------------------------------------
-- 17. 机密附件下载授权申请（附件 3 为密级 2，需授权）
-- ---------------------------------------------------------------------------
INSERT INTO cms_download_apply (apply_id, attachment_id, applicant_id, reason, status, approver_id, expire_time, create_time) VALUES
(1, 3, 4, '需要核对评审专家名单以确认回避关系', 0, NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(2, 3, 2, '组织评审会议需要联系专家',           1, 1, DATE_ADD(NOW(), INTERVAL 25 MINUTE), DATE_SUB(NOW(), INTERVAL 5 HOUR));
