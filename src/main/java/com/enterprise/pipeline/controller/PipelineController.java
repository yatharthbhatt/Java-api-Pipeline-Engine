package com.enterprise.pipeline.controller;

import com.enterprise.pipeline.dto.JobStatusResponse;
import com.enterprise.pipeline.model.*;
import com.enterprise.pipeline.repository.PipelineConfigRepository;
import com.enterprise.pipeline.repository.PipelineJobRepository;
import com.enterprise.pipeline.repository.PipelineLogRepository;
import com.enterprise.pipeline.service.PipelineExecutor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/pipelines")
@Tag(name = "Pipeline Management", description = "Pipeline CRUD, triggering, file upload, and job status tracking")
public class PipelineController {

    private final PipelineConfigRepository configRepository;
    private final PipelineJobRepository jobRepository;
    private final PipelineLogRepository logRepository;
    private final PipelineExecutor pipelineExecutor;

    public PipelineController(PipelineConfigRepository configRepository,
                              PipelineJobRepository jobRepository,
                              PipelineLogRepository logRepository,
                              PipelineExecutor pipelineExecutor) {
        this.configRepository = configRepository;
        this.jobRepository = jobRepository;
        this.logRepository = logRepository;
        this.pipelineExecutor = pipelineExecutor;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new pipeline configuration")
    public ResponseEntity<?> createPipeline(@RequestBody PipelineConfig config) {
        if (configRepository.findByName(config.getName()).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Pipeline with name '" + config.getName() + "' already exists"));
        }
        PipelineConfig saved = configRepository.save(config);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    @Operation(summary = "List all pipeline configurations")
    public ResponseEntity<List<PipelineConfig>> listPipelines() {
        return ResponseEntity.ok(configRepository.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get pipeline configuration by ID")
    public ResponseEntity<?> getPipeline(@PathVariable("id") Long id) {
        return configRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/trigger")
    @Operation(summary = "Manually trigger a pipeline", description = "Returns 202 Accepted with a Job ID for tracking")
    public ResponseEntity<?> triggerPipeline(@PathVariable("id") Long id, Authentication auth) {
        Optional<PipelineConfig> configOpt = configRepository.findById(id);
        if (configOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        String jobId = UUID.randomUUID().toString();
        PipelineJob job = new PipelineJob(jobId, configOpt.get(), auth.getName());
        jobRepository.save(job);

        // Trigger with empty data (manual trigger)
        pipelineExecutor.executePipeline(job,
                new java.io.ByteArrayInputStream("header\nvalue".getBytes()));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "ACCEPTED");
        response.put("jobId", jobId);
        response.put("message", "Pipeline triggered. Use GET /api/jobs/" + jobId + " to track progress.");

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping("/{id}/upload")
    @Operation(summary = "Upload a file and trigger pipeline processing",
            description = "Upload CSV/JSON file. Returns 202 Accepted with Job ID.")
    public ResponseEntity<?> uploadAndProcess(@PathVariable("id") Long id,
                                              @RequestParam("file") MultipartFile file,
                                              Authentication auth) {
        Optional<PipelineConfig> configOpt = configRepository.findById(id);
        if (configOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }

        try {
            String jobId = UUID.randomUUID().toString();
            PipelineJob job = new PipelineJob(jobId, configOpt.get(), auth.getName());
            jobRepository.save(job);

            pipelineExecutor.executePipeline(job, file.getInputStream());

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "ACCEPTED");
            response.put("jobId", jobId);
            response.put("fileName", file.getOriginalFilename());
            response.put("fileSize", file.getSize());
            response.put("message", "File uploaded and pipeline triggered. Track at GET /api/jobs/" + jobId);

            return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to process file: " + e.getMessage()));
        }
    }

    @GetMapping("/jobs")
    @Operation(summary = "List recent pipeline jobs")
    public ResponseEntity<List<JobStatusResponse>> listJobs() {
        List<PipelineJob> jobs = jobRepository.findTop20ByOrderByCreatedAtDesc();
        List<JobStatusResponse> responses = jobs.stream()
                .map(this::toJobStatusResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/jobs/{jobId}")
    @Operation(summary = "Get job status by Job ID", description = "Track pipeline execution progress in real-time")
    public ResponseEntity<?> getJobStatus(@PathVariable("jobId") String jobId) {
        Optional<PipelineJob> jobOpt = jobRepository.findByJobId(jobId);
        if (jobOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(toJobStatusResponse(jobOpt.get()));
    }

    @GetMapping("/jobs/{jobId}/logs")
    @Operation(summary = "Get logs for a specific job")
    public ResponseEntity<?> getJobLogs(@PathVariable("jobId") String jobId) {
        List<PipelineLog> logs = logRepository.findByJobIdOrderByTimestampAsc(jobId);
        return ResponseEntity.ok(logs);
    }

    private JobStatusResponse toJobStatusResponse(PipelineJob job) {
        JobStatusResponse response = new JobStatusResponse();
        response.setJobId(job.getJobId());
        response.setPipelineName(job.getPipelineConfig().getName());
        response.setStatus(job.getStatus());
        response.setTotalRows(job.getTotalRows());
        response.setProcessedRows(job.getProcessedRows());
        response.setProgressPercent(job.getTotalRows() > 0
                ? Math.round((double) job.getProcessedRows() / job.getTotalRows() * 100.0)
                : 0);
        response.setRetryCount(job.getRetryCount());
        response.setErrorMessage(job.getErrorMessage());
        response.setTriggeredBy(job.getTriggeredBy());
        response.setStartTime(job.getStartTime());
        response.setEndTime(job.getEndTime());
        response.setCreatedAt(job.getCreatedAt());
        return response;
    }
}
