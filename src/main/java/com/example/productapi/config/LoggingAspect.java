package com.example.productapi.config;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * AOP aspect that wraps every service-layer method with structured logging.
 * TraceId and SpanId are injected automatically by Micrometer Tracing
 * via the MDC pattern: %X{traceId} / %X{spanId} in application.properties.
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class LoggingAspect {

    private final Tracer tracer;

    @Around("execution(* com.example.productapi.service..*(..))")
    public Object logServiceMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        String className  = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        Span currentSpan = tracer.currentSpan();
        String traceId = currentSpan != null ? currentSpan.context().traceId() : "N/A";
        String spanId  = currentSpan != null ? currentSpan.context().spanId()  : "N/A";

        log.info("[ENTER] {}.{}() | traceId={} spanId={} | args={}",
                className, methodName, traceId, spanId,
                Arrays.toString(joinPoint.getArgs()));

        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            long elapsed = System.currentTimeMillis() - start;
            log.info("[EXIT]  {}.{}() | traceId={} spanId={} | elapsed={}ms",
                    className, methodName, traceId, spanId, elapsed);
            return result;
        } catch (Exception ex) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("[ERROR] {}.{}() | traceId={} spanId={} | elapsed={}ms | error={}",
                    className, methodName, traceId, spanId, elapsed, ex.getMessage());
            throw ex;
        }
    }

    @Around("execution(* com.example.productapi.messaging..*(..))")
    public Object logMessagingMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getName();

        Span currentSpan = tracer.currentSpan();
        String traceId = currentSpan != null ? currentSpan.context().traceId() : "N/A";

        log.info("[MQ] {}.{}() | traceId={}", 
                joinPoint.getSignature().getDeclaringType().getSimpleName(), methodName, traceId);

        Object result = joinPoint.proceed();
        log.info("[MQ-DONE] {}() | traceId={}", methodName, traceId);
        return result;
    }
}