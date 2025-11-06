package com.pay_my_buddy.configuration;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AutoLoggingConfig {

    private static final Logger logger = LogManager.getLogger(AutoLoggingConfig.class);

    @Pointcut("within(com.pay_my_buddy..*)")
    public void appLayers() {}

    @Around("appLayers()")
    public Object logAround(ProceedingJoinPoint joinPoint) throws Throwable {
        // On récupère les infos de la méthode
        var signature = (org.aspectj.lang.reflect.MethodSignature) joinPoint.getSignature();
        Class<?> declaringType = signature.getDeclaringType();
        String className = declaringType.getSimpleName();
        String methodName = signature.getName();
        String layer = resolveLayer(declaringType);

        long start = System.currentTimeMillis();

        logger.info("[{}] → {}.{}()", layer, className, methodName);

        try {
        Object result = joinPoint.proceed();

        long duration = System.currentTimeMillis() - start;

        logger.info("[{}] ← {}.{}() ({} ms)", layer, className, methodName, duration);

        return result;
        } catch (Exception ex) {
            long duration = System.currentTimeMillis() - start;

            logger.error("[{}] ✖ {}.{}() a levé {} après {} ms : {}",
                    layer, className, methodName, ex.getClass().getSimpleName(), duration, ex.getMessage(), ex);

            throw ex;
        }
    }

    private String resolveLayer(Class<?> type) {
        String packageName = type.getPackageName();
        if (packageName.contains(".controller")) {
            return "CONTROLLER";
        } else if (packageName.contains(".service")) {
            return "SERVICE";
        } else if (packageName.contains(".repository")) {
            return "REPOSITORY";
        } else {
            return "OTHER";
        }
    }
}
