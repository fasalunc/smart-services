package com.demo.chatbot.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {
    private static final Logger logger = LogManager.getLogger(RequestLoggingInterceptor.class);
    private static final String START_TIME = "startTime";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME, System.currentTimeMillis());
        logger.info("[REQUEST] {} {} (context: {})",
                request.getMethod(), request.getRequestURI(), request.getContextPath());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Long start = (Long) request.getAttribute(START_TIME);
        long duration = start != null ? (System.currentTimeMillis() - start) : -1;
        logger.info("[RESPONSE] {} {} (context: {}) took {} ms",
                request.getMethod(), request.getRequestURI(), request.getContextPath(), duration);
    }
}
