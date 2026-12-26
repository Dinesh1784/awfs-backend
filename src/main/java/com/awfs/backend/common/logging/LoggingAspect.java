package com.awfs.backend.common.logging;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Logs start, completion and exceptions for every bean under com.awfs.backend. */
@Aspect
@Component
public class LoggingAspect {

    private static final Logger logger = LoggerFactory.getLogger(LoggingAspect.class);

    @Pointcut("within(com.awfs.backend..*)"
            + " && !within(com.awfs.backend.common.logging..*)"
            + " && !within(com.awfs.backend.common.config..*)"
            + " && !within(com.awfs.backend.billing.pdf.GymProperties)"
            + " && !within(com.awfs.backend.AwfsBackendApplication)")
    public void applicationPackage() {
    }

    @Before("applicationPackage()")
    public void logMethodStart(JoinPoint joinPoint) {
        logger.info(">>> Started with method : {}.{}",
                joinPoint.getSignature().getDeclaringTypeName(),
                joinPoint.getSignature().getName());
    }

    @AfterReturning("applicationPackage()")
    public void logMethodEnd(JoinPoint joinPoint) {
        logger.info(">>> Completed Execution of method : {}.{}",
                joinPoint.getSignature().getDeclaringTypeName(),
                joinPoint.getSignature().getName());
    }

    @AfterThrowing(pointcut = "applicationPackage()", throwing = "exception")
    public void logException(JoinPoint joinPoint, Throwable exception) {
        logger.error("Exception in {} : {}", joinPoint.getSignature().getDeclaringTypeName(),
                joinPoint.getSignature().getName());
        logger.error("Exception Stack Trace", exception);
    }
}
