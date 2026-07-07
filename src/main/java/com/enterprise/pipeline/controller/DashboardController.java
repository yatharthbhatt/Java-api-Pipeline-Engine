package com.enterprise.pipeline.controller;

import com.enterprise.pipeline.model.PipelineJob;
import com.enterprise.pipeline.model.SystemLog;
import com.enterprise.pipeline.repository.*;
import com.enterprise.pipeline.service.MetricsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
public class DashboardController {

    private final MetricsService metricsService;
    private final PipelineJobRepository jobRepository;
    private final PipelineConfigRepository configRepository;
    private final DynamicEndpointRepository endpointRepository;
    private final SystemLogRepository systemLogRepository;

    public DashboardController(MetricsService metricsService,
                               PipelineJobRepository jobRepository,
                               PipelineConfigRepository configRepository,
                               DynamicEndpointRepository endpointRepository,
                               SystemLogRepository systemLogRepository) {
        this.metricsService = metricsService;
        this.jobRepository = jobRepository;
        this.configRepository = configRepository;
        this.endpointRepository = endpointRepository;
        this.systemLogRepository = systemLogRepository;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping({"/dashboard", "/dashboard/"})
    public String dashboard(Model model) {
        // Pipeline Stats
        Map<String, Object> pipelineStats = metricsService.getPipelineStats();
        model.addAttribute("pipelineStats", pipelineStats);

        // API Traffic
        Map<String, Object> apiTraffic = metricsService.getApiTraffic();
        model.addAttribute("apiTraffic", apiTraffic);

        // System Health
        Map<String, Object> systemHealth = metricsService.getSystemHealth();
        model.addAttribute("systemHealth", systemHealth);

        // Recent Jobs
        List<PipelineJob> recentJobs = jobRepository.findTop20ByOrderByCreatedAtDesc();
        model.addAttribute("recentJobs", recentJobs);

        // Configs and Endpoints counts
        model.addAttribute("totalPipelines", configRepository.count());
        model.addAttribute("totalEndpoints", endpointRepository.count());

        // Recent Logs
        List<SystemLog> recentLogs = systemLogRepository.findTop200ByOrderByTimestampDesc();
        model.addAttribute("recentLogs", recentLogs);

        return "dashboard";
    }

    // API endpoints for AJAX polling from dashboard JS
    @GetMapping("/dashboard/api/stats")
    @ResponseBody
    public Map<String, Object> getStats() {
        return metricsService.getPipelineStats();
    }

    @GetMapping("/dashboard/api/traffic")
    @ResponseBody
    public Map<String, Object> getTraffic() {
        return metricsService.getApiTraffic();
    }

    @GetMapping("/dashboard/api/health")
    @ResponseBody
    public Map<String, Object> getHealth() {
        return metricsService.getSystemHealth();
    }

    @GetMapping("/dashboard/api/jobs")
    @ResponseBody
    public List<PipelineJob> getRecentJobs() {
        return jobRepository.findTop20ByOrderByCreatedAtDesc();
    }

    @GetMapping("/dashboard/api/logs")
    @ResponseBody
    public List<SystemLog> getRecentLogs() {
        return systemLogRepository.findTop200ByOrderByTimestampDesc();
    }
}
