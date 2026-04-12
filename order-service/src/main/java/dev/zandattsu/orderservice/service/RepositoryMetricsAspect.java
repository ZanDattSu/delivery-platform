package dev.zandattsu.orderservice.service;

import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Aspect
@Component
@RequiredArgsConstructor
public class RepositoryMetricsAspect {

    private final OrderMetrics orderMetrics;

    @Around("execution(* dev.zandattsu.orderservice.domain.*Repository.*(..))")
    public Object instrumentRepositoryMethods(ProceedingJoinPoint pjp) throws Throwable {
        String methodName = pjp.getSignature().getName();
        boolean write = isWriteMethod(methodName);

        long startedAt = System.nanoTime();
        orderMetrics.recordDbOperationStart(write);
        try {
            Object result = pjp.proceed();
            orderMetrics.recordDbOperationSuccess(
                    methodName,
                    write,
                    Duration.ofNanos(System.nanoTime() - startedAt)
            );
            return result;
        } catch (Throwable ex) {
            orderMetrics.recordDbOperationError(
                    methodName,
                    write,
                    Duration.ofNanos(System.nanoTime() - startedAt)
            );
            throw ex;
        }
    }

    private boolean isWriteMethod(String methodName) {
        return methodName.startsWith("save")
                || methodName.startsWith("delete")
                || methodName.startsWith("update")
                || methodName.startsWith("insert");
    }
}
