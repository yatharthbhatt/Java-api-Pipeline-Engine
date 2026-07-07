package com.enterprise.pipeline.controller;

import com.enterprise.pipeline.dto.JobStatusResponse;
import com.enterprise.pipeline.model.PipelineJob;
import com.enterprise.pipeline.model.PipelineLog;
import com.enterprise.pipeline.repository.PipelineJobRepository;
import com.enterprise.pipeline.repository.PipelineLogRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/jobs")
@Tag(name = "Job Tracking", description = "Pipeline job status and log tracking")
public class JobController {

    private final PipelineJobRepository jobRepository;
    private final PipelineLogRepository logRepository;

    public JobController(PipelineJobRepository jobRepository, PipelineLogRepository logRepository) {
        this.jobRepository = jobRepository;
        this.logRepository = logRepository;
    }

    @GetMapping
    @Operation(summary = "List recent pipeline jobs")
    public ResponseEntity<List<JobStatusResponse>> listJobs() {
        List<JobStatusResponse> jobs = jobRepository.findTop20ByOrderByCreatedAtDesc().stream()
                .map(this::toJobStatusResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(jobs);
    }

    @GetMapping("/{jobId}")
    @Operation(summary = "Get job status by Job ID")
    public ResponseEntity<?> getJobStatus(@PathVariable("jobId") String jobId) {
        Optional<PipelineJob> jobOpt = jobRepository.findByJobId(jobId);
        if (jobOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(toJobStatusResponse(jobOpt.get()));
    }

    @GetMapping("/{jobId}/logs")
    @Operation(summary = "Get logs for a specific job")
    public ResponseEntity<List<PipelineLog>> getJobLogs(@PathVariable("jobId") String jobId) {
        return ResponseEntity.ok(logRepository.findByJobIdOrderByTimestampAsc(jobId));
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
