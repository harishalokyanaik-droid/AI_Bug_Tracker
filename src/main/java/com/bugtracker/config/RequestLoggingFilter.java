package com.bugtracker.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * Logs every inbound HTTP request with method, URI, status code, and duration.
 * Assigns a unique X-Request-Id header to each request for traceability.
 */
@Slf4j
@Component
@Order(1)
public class RequestLoggingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest  request  = (HttpServletRequest)  req;
        HttpServletResponse response = (HttpServletResponse) res;

        String requestId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        long   startTime = System.currentTimeMillis();

        // Attach request ID so it appears in downstream logs
        response.setHeader("X-Request-Id", requestId);

        String method = request.getMethod();
        String uri    = request.getRequestURI();
        String query  = request.getQueryString();
        String full   = query != null ? uri + "?" + query : uri;

        // Skip noisy static-asset and health-ping requests from verbose logging
        boolean isAsset = uri.startsWith("/css/") || uri.startsWith("/js/")
                       || uri.startsWith("/favicon") || uri.equals("/api/health/ping");

        if (!isAsset) {
            log.info("[{}] --> {} {}", requestId, method, full);
        }

        try {
            chain.doFilter(req, res);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            int  status   = response.getStatus();

            if (!isAsset) {
                if (status >= 500) {
                    log.error("[{}] <-- {} {} | {} ms", requestId, status, full, duration);
                } else if (status >= 400) {
                    log.warn("[{}] <-- {} {} | {} ms",  requestId, status, full, duration);
                } else {
                    log.info("[{}] <-- {} {} | {} ms",  requestId, status, full, duration);
                }
            }
        }
    }
}
