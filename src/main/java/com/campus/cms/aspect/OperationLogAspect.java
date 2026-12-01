package com.campus.cms.aspect;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.SysOperationLog;
import com.campus.cms.entity.SysUser;
import com.campus.cms.mapper.SysOperationLogMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志切面（公共模块）。
 *
 * <p>拦截标注 {@code @OperationLog} 的方法，把「谁 / 什么时间 / 调了什么接口 /
 * 参数 / 耗时 / 成功失败」写入 {@code sys_operation_log}。
 *
 * <p>两个关键设计：
 * <ol>
 *   <li><b>日志写失败绝不能影响主流程</b>：整段落库包在 try-catch 里，
 *       只打 warn。否则审计系统本身会成为业务故障源。</li>
 *   <li><b>异常必须继续抛出</b>：记录完再 {@code throw}，
 *       不能吞掉异常，否则事务回滚和全局异常处理都会失效。</li>
 * </ol>
 */
@Aspect
@Component
@Order(2)
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    /** 参数快照最长保留字符数，防止大 JSON 撑爆字段 */
    private static final int MAX_PARAMS_LENGTH = 1800;

    @Autowired
    private SysOperationLogMapper logMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Around("@annotation(operationLog)")
    public Object record(ProceedingJoinPoint pjp, OperationLog operationLog) throws Throwable {
        long start = System.currentTimeMillis();

        SysOperationLog record = new SysOperationLog();
        SysUser user = UserContext.get();
        if (user != null) {
            record.setUserId(user.getUserId());
            record.setUsername(user.getUsername());
        }

        MethodSignature signature = (MethodSignature) pjp.getSignature();
        record.setMethod(signature.getDeclaringType().getSimpleName() + "." + signature.getName());
        record.setOperation(operationLog.value());

        HttpServletRequest request = currentRequest();
        if (request != null) {
            record.setRequestUri(request.getRequestURI());
            record.setRequestIp(clientIp(request));
        }

        if (operationLog.saveParams()) {
            record.setParams(snapshotArgs(pjp.getArgs()));
        }

        try {
            Object result = pjp.proceed();
            record.setStatus(1);
            return result;
        } catch (Throwable ex) {
            record.setStatus(0);
            String msg = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            record.setErrorMsg(msg.length() > 500 ? msg.substring(0, 500) : msg);
            // 记录后继续抛出，交给全局异常处理；吞掉会破坏事务回滚语义
            throw ex;
        } finally {
            record.setExecuteTime(System.currentTimeMillis() - start);
            try {
                logMapper.insert(record);
            } catch (Exception ignore) {
                log.warn("操作日志写入失败，不影响主流程：{}", record.getOperation(), ignore);
            }
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        }
        return null;
    }

    /**
     * 取真实客户端 IP。
     * 经过 Nginx 反向代理后 {@code getRemoteAddr()} 会变成代理地址，
     * 所以优先读 {@code X-Forwarded-For}。
     */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            int comma = forwarded.indexOf(',');
            return comma > 0 ? forwarded.substring(0, comma).trim() : forwarded.trim();
        }
        return request.getRemoteAddr();
    }

    /**
     * 把方法参数序列化成 JSON 片段做快照。
     * 跳过不能/不应序列化的类型（请求、响应、会话、上传文件）。
     */
    private String snapshotArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        List<Object> safe = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null
                    || arg instanceof HttpServletRequest
                    || arg instanceof HttpServletResponse
                    || arg instanceof HttpSession
                    || arg instanceof MultipartFile) {
                continue;
            }
            safe.add(arg);
        }
        if (safe.isEmpty()) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(safe.size() == 1 ? safe.get(0) : safe);
            return json.length() > MAX_PARAMS_LENGTH ? json.substring(0, MAX_PARAMS_LENGTH) : json;
        } catch (Exception e) {
            return "[参数序列化失败:" + e.getClass().getSimpleName() + "]";
        }
    }
}
