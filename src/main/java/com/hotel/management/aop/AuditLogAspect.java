package com.hotel.management.aop;

import com.hotel.management.message.BaseMessage;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Map;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class AuditLogAspect {

    private final RabbitTemplate rabbitTemplate;

    @AfterReturning(
        pointcut = "execution(* com.hotel.management.controller.*.*(..))",
        returning = "result")
    public void audit(JoinPoint joinPoint, Object result) {
        String method = joinPoint.getSignature().toShortString();

        HttpServletRequest request =
            ((ServletRequestAttributes) RequestContextHolder
                .currentRequestAttributes()).getRequest();
        String httpMethod = request.getMethod();
        if ("GET".equalsIgnoreCase(httpMethod)) return;

        Map<String, Object> auditData = Map.of(
            "method", method,
            "httpMethod", httpMethod,
            "uri", request.getRequestURI(),
            "operator", getCurrentUser(),
            "timestamp", LocalDateTime.now().toString()
        );

        BaseMessage<Map<String, Object>> message =
            BaseMessage.of("hotel.audit." + httpMethod.toLowerCase(), auditData);

        rabbitTemplate.convertAndSend("hotel.exchange",
            "hotel.audit." + httpMethod.toLowerCase(), message);
    }

    private String getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "anonymous";
    }
}
