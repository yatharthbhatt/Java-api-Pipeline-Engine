package com.enterprise.pipeline.config;

import com.enterprise.pipeline.model.SystemLog;
import com.enterprise.pipeline.repository.SystemLogRepository;
import com.enterprise.pipeline.service.MetricsService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Intercepts all API requests to record metrics and system logs for the dashboard.
 */
@Component
public class ApiMetricsFilter extends OncePerRequestFilter {

    private final MetricsService metricsService;
    private final SystemLogRepository systemLogRepository;

    public ApiMetricsFilter(MetricsService metricsService, SystemLogRepository systemLogRepository) {
        this.metricsService = metricsService;
        this.systemLogRepository = systemLogRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long startTime = System.currentTimeMillis();

        filterChain.doFilter(request, response);

        long duration = System.currentTimeMillis() - startTime;
        String endpoint = request.getRequestURI();
        String method = request.getMethod();
        int status = response.getStatus();
        String username = request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "anonymous";

        // Only track API requests, not static resources
        if (endpoint.startsWith("/api/") || endpoint.startsWith("/dashboard/")) {
            try {
                metricsService.recordApiMetric(endpoint, method, status, duration, username);

                // Log significant API events to system logs
                if (status >= 400) {
                    systemLogRepository.save(new SystemLog(
                            status >= 500 ? "ERROR" : "WARN",
                            "ApiMetricsFilter",
                            Thread.currentThread().getName(),
                            method + " " + endpoint + " → " + status + " (" + duration + "ms)",
                            null
                    ));
                }
            } catch (Exception e) {
                // Don't let metrics recording break the request
            }
        }
    }
}
