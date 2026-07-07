package com.enterprise.pipeline.service;

import com.enterprise.pipeline.model.ApiMetric;
import com.enterprise.pipeline.model.JobStatus;
import com.enterprise.pipeline.repository.ApiMetricRepository;
import com.enterprise.pipeline.repository.PipelineJobRepository;
import com.enterprise.pipeline.repository.SystemLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Aggregates metrics for the dashboard: API traffic, pipeline stats, system health.
 */
@Service
public class MetricsService {

    private final PipelineJobRepository jobRepository;
    private final ApiMetricRepository metricRepository;
    private final SystemLogRepository systemLogRepository;

    public MetricsService(PipelineJobRepository jobRepository,
                          ApiMetricRepository metricRepository,
                          SystemLogRepository systemLogRepository) {
        this.jobRepository = jobRepository;
        this.metricRepository = metricRepository;
        this.systemLogRepository = systemLogRepository;
    }

    /**
     * Get pipeline job statistics (success/failure counts).
     */
    public Map<String, Object> getPipelineStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalJobs", jobRepository.count());
        stats.put("completed", jobRepository.countByStatus(JobStatus.COMPLETED));
        stats.put("failed", jobRepository.countByStatus(JobStatus.FAILED));
        stats.put("running", jobRepository.countByStatus(JobStatus.RUNNING));
        stats.put("pending", jobRepository.countByStatus(JobStatus.PENDING));
        stats.put("last24h", jobRepository.countJobsSince(LocalDateTime.now().minusHours(24)));
        return stats;
    }

    /**
     * Get API traffic data per hour for the last 24 hours.
     */
    public Map<String, Object> getApiTraffic() {
        Map<String, Object> traffic = new LinkedHashMap<>();
        LocalDateTime since = LocalDateTime.now().minusHours(24);

        traffic.put("totalRequests", metricRepository.countRequestsSince(since));

        List<Object[]> hourlyData = metricRepository.countRequestsPerHourSince(since);
        List<String> labels = new ArrayList<>();
        List<Long> values = new ArrayList<>();

        for (Object[] row : hourlyData) {
            labels.add(row[0] + ":00");
            values.add((Long) row[1]);
        }

        traffic.put("labels", labels);
        traffic.put("values", values);
        return traffic;
    }

    /**
     * Record an API request metric.
     */
    public void recordApiMetric(String endpoint, String method, int statusCode, long responseTimeMs, String username) {
        ApiMetric metric = new ApiMetric(endpoint, method, statusCode, responseTimeMs, username);
        metricRepository.save(metric);
    }

    /**
     * Get system health summary.
     */
    public Map<String, Object> getSystemHealth() {
        Map<String, Object> health = new LinkedHashMap<>();

        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory() / (1024 * 1024);
        long totalMemory = runtime.totalMemory() / (1024 * 1024);
        long freeMemory = runtime.freeMemory() / (1024 * 1024);
        long usedMemory = totalMemory - freeMemory;

        health.put("maxMemoryMB", maxMemory);
        health.put("usedMemoryMB", usedMemory);
        health.put("freeMemoryMB", freeMemory);
        health.put("memoryUsagePercent", Math.round((double) usedMemory / maxMemory * 100));
        health.put("availableProcessors", runtime.availableProcessors());
        health.put("uptimeMs", System.currentTimeMillis());
        health.put("status", "HEALTHY");

        return health;
    }
}
