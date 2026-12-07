package com.campus.cms.common;

/**
 * 内容状态常量与流转判断。
 *
 * <p>六个状态：草稿、待审核、复审中、已发布、已驳回、已下线。
 * <p>业务代码不直接比较数字，而是调用这里的判断方法。这样新增状态时只需要改一处，
 * 也不会出现“某处漏判导致草稿被当成已发布”的问题。
 */
public final class ArticleStatus {

    /** 草稿：作者可自由编辑，未进入审批 */
    public static final int DRAFT = 0;
    /** 待审核：已生成一级审批任务，等栏目编辑初审 */
    public static final int PENDING = 1;
    /** 复审中：初审通过，等总编终审 */
    public static final int REVIEWING = 2;
    /** 已发布：终审通过，前台可见 */
    public static final int PUBLISHED = 3;
    /** 已驳回：任一级驳回，作者需修改后重新提交 */
    public static final int REJECTED = 4;
    /** 已下线：下线申请通过，前台不可见 */
    public static final int OFFLINE = 5;

    private ArticleStatus() {
    }

    public static String name(Integer status) {
        if (status == null) {
            return "未知";
        }
        switch (status) {
            case DRAFT:
                return "草稿";
            case PENDING:
                return "待审核";
            case REVIEWING:
                return "复审中";
            case PUBLISHED:
                return "已发布";
            case REJECTED:
                return "已驳回";
            case OFFLINE:
                return "已下线";
            default:
                return "未知";
        }
    }

    /** 草稿、已驳回、已下线的可以提交审核（下线后重新上架也要重新走审批） */
    public static boolean canSubmit(Integer status) {
        return status != null
                && (status == DRAFT || status == REJECTED || status == OFFLINE);
    }

    /** 已发布的才能提交下线申请 */
    public static boolean canApplyOffline(Integer status) {
        return status != null && status == PUBLISHED;
    }

    /** 审批中的文章不允许编辑或删除 */
    public static boolean isInApproval(Integer status) {
        return status != null && (status == PENDING || status == REVIEWING);
    }
}
