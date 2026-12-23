package com.university.sms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.sms.security.SecurityUtils;
import com.university.sms.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Audit log: after every successful POST / PUT / PATCH / DELETE on a controller, writes who did it,
 * what kind of record, its id, the request data (passwords masked) and the IP address.
 */
@Aspect
@Component
public class AuditAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditAspect.class);

    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public AuditAspect(AuditService auditService, ObjectMapper objectMapper) {
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Around("within(com.university.sms.controller..*) && ("
            + "@annotation(org.springframework.web.bind.annotation.PostMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.PutMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.PatchMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.DeleteMapping))")
    public Object audit(ProceedingJoinPoint pjp) throws Throwable {
        Object result = pjp.proceed();
        try {
            Method m = ((MethodSignature) pjp.getSignature()).getMethod();
            if (m.isAnnotationPresent(NoAudit.class)) return result;
            String action = m.isAnnotationPresent(DeleteMapping.class) ? "DELETE"
                    : m.isAnnotationPresent(PostMapping.class) ? "CREATE" : "UPDATE";
            String entity = pjp.getTarget().getClass().getSimpleName().replace("Controller", "");
            String id = idFromResult(result);
            if (id == null) id = idFromPath(m, pjp.getArgs());
            String details = m.getName() + " " + describeArgs(m, pjp.getArgs());
            auditService.record(SecurityUtils.currentUsername(), action, entity, id, details, clientIp());
        } catch (Exception e) {
            log.warn("Could not write audit log entry: {}", e.getMessage());
        }
        return result;
    }

    private String idFromResult(Object result) {
        Object body = result instanceof ResponseEntity<?> re ? re.getBody() : result;
        if (body == null) return null;
        try {
            Method idAccessor = body.getClass().getMethod("id");
            Object v = idAccessor.invoke(body);
            return v == null ? null : v.toString();
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private String idFromPath(Method m, Object[] args) {
        Annotation[][] ann = m.getParameterAnnotations();
        for (int i = 0; i < args.length; i++) {
            for (Annotation a : ann[i]) {
                if (a instanceof PathVariable && args[i] != null) return args[i].toString();
            }
        }
        return null;
    }

    private String describeArgs(Method m, Object[] args) {
        Map<String, Object> out = new LinkedHashMap<>();
        var params = m.getParameters();
        for (int i = 0; i < args.length; i++) {
            Object a = args[i];
            if (a instanceof MultipartFile f) out.put(params[i].getName(), "file:" + f.getOriginalFilename());
            else if (a == null || a instanceof HttpServletRequest) continue;
            else out.put(params[i].getName(), a);
        }
        try {
            return objectMapper.writeValueAsString(out)
                    .replaceAll("(?i)(\"[a-z]*password\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"", "$1\"***\"");
        } catch (Exception e) {
            return out.keySet().toString();
        }
    }

    private String clientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes sra) {
            HttpServletRequest req = sra.getRequest();
            String fwd = req.getHeader("X-Forwarded-For");
            return fwd != null ? fwd.split(",")[0].trim() : req.getRemoteAddr();
        }
        return null;
    }
}
