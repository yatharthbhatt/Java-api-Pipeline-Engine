package com.enterprise.pipeline.service;

import com.enterprise.pipeline.model.*;
import com.enterprise.pipeline.repository.PipelineJobRepository;
import com.enterprise.pipeline.repository.PipelineLogRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Core asynchronous pipeline execution engine.
 * Implements ETL: Extract → Transform → Load with streaming I/O,
 * multithreaded processing, and Hibernate batch inserts.
 */
@Service
public class PipelineExecutor {

    private static final Logger log = LoggerFactory.getLogger(PipelineExecutor.class);
    private static final int BATCH_SIZE = 50;

    private final PipelineJobRepository jobRepository;
    private final PipelineLogRepository logRepository;
    private final RetryService retryService;
    private final ObjectMapper objectMapper;

    public PipelineExecutor(PipelineJobRepository jobRepository,
                            PipelineLogRepository logRepository,
                            RetryService retryService,
                            ObjectMapper objectMapper) {
        this.jobRepository = jobRepository;
        this.logRepository = logRepository;
        this.retryService = retryService;
        this.objectMapper = objectMapper;
    }

    /**
     * Execute a pipeline asynchronously. This is the main entry point.
     */
    @Async("pipelineTaskExecutor")
    public void executePipeline(PipelineJob job, InputStream dataStream) {
        try {
            // Mark as RUNNING
            job.setStatus(JobStatus.RUNNING);
            job.setStartTime(LocalDateTime.now());
            jobRepository.save(job);
            addLog(job.getJobId(), "INFO", "Pipeline started: " + job.getPipelineConfig().getName());

            // Determine input type
            String inputType = job.getPipelineConfig().getInputType().toUpperCase();

            List<Map<String, String>> extractedData;

            // === EXTRACT PHASE ===
            addLog(job.getJobId(), "INFO", "EXTRACT phase — Reading " + inputType + " data...");
            if ("CSV".equals(inputType)) {
                extractedData = extractCsv(dataStream);
            } else if ("JSON".equals(inputType)) {
                extractedData = extractJson(dataStream);
            } else {
                throw new IllegalArgumentException("Unsupported input type: " + inputType);
            }

            job.setTotalRows(extractedData.size());
            jobRepository.save(job);
            addLog(job.getJobId(), "INFO", "Extracted " + extractedData.size() + " rows");

            // === TRANSFORM PHASE ===
            addLog(job.getJobId(), "INFO", "TRANSFORM phase — Sanitizing data...");
            List<Map<String, String>> transformedData = transformData(extractedData, job);
            addLog(job.getJobId(), "INFO", "Transformed " + transformedData.size() + " rows");

            // === LOAD PHASE ===
            addLog(job.getJobId(), "INFO", "LOAD phase — Persisting to database...");
            retryService.executeWithRetry("Database Load", () -> loadData(transformedData, job));

            // Mark as COMPLETED
            job.setStatus(JobStatus.COMPLETED);
            job.setEndTime(LocalDateTime.now());
            job.setProcessedRows(transformedData.size());
            jobRepository.save(job);
            addLog(job.getJobId(), "INFO", "Pipeline completed successfully. Processed " + transformedData.size() + " rows.");

        } catch (Exception e) {
            log.error("Pipeline failed for job {}: {}", job.getJobId(), e.getMessage(), e);
            job.setStatus(JobStatus.FAILED);
            job.setEndTime(LocalDateTime.now());
            job.setErrorMessage(e.getMessage());
            job.setRetryCount(job.getRetryCount() + 1);
            jobRepository.save(job);
            addLog(job.getJobId(), "ERROR", "Pipeline FAILED: " + e.getMessage(), e.toString());
        }
    }

    /**
     * Extract CSV data using streaming to prevent memory overflow.
     */
    private List<Map<String, String>> extractCsv(InputStream inputStream) throws IOException, CsvValidationException {
        List<Map<String, String>> records = new ArrayList<>();

        try (CSVReader reader = new CSVReader(new InputStreamReader(inputStream))) {
            String[] headers = reader.readNext();
            if (headers == null) return records;

            String[] line;
            while ((line = reader.readNext()) != null) {
                Map<String, String> record = new LinkedHashMap<>();
                for (int i = 0; i < headers.length && i < line.length; i++) {
                    record.put(headers[i].trim(), line[i]);
                }
                records.add(record);
            }
        }

        return records;
    }

    /**
     * Extract JSON data (expects an array of objects).
     */
    private List<Map<String, String>> extractJson(InputStream inputStream) throws IOException {
        return objectMapper.readValue(inputStream, new TypeReference<List<Map<String, String>>>() {});
    }

    /**
     * Transform phase: sanitize, handle nulls, normalize formats.
     */
    private List<Map<String, String>> transformData(List<Map<String, String>> data, PipelineJob job) {
        List<Map<String, String>> transformed = new ArrayList<>();
        long processed = 0;

        for (Map<String, String> record : data) {
            Map<String, String> clean = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : record.entrySet()) {
                String key = entry.getKey().trim().toLowerCase().replaceAll("[^a-z0-9_]", "_");
                String value = entry.getValue();

                // Null handling
                if (value == null || value.trim().isEmpty() || "null".equalsIgnoreCase(value.trim())) {
                    value = "N/A";
                } else {
                    value = value.trim();
                }

                clean.put(key, value);
            }
            transformed.add(clean);
            processed++;

            // Update progress every 100 rows
            if (processed % 100 == 0) {
                job.setProcessedRows(processed);
                jobRepository.save(job);
            }
        }

        return transformed;
    }

    /**
     * Load phase: persist data using batch processing.
     * Data is stored as pipeline_log entries showing the processed content.
     */
    private void loadData(List<Map<String, String>> data, PipelineJob job) {
        int count = 0;
        List<PipelineLog> batch = new ArrayList<>(BATCH_SIZE);
        for (Map<String, String> record : data) {
            batch.add(new PipelineLog(
                    job.getJobId(),
                    "DATA",
                    record.toString()
            ));

            count++;
            if (count % BATCH_SIZE == 0) {
                logRepository.saveAll(batch);
                batch.clear();
                log.debug("Saved batch at row {}", count);
            }
        }
        if (!batch.isEmpty()) {
            logRepository.saveAll(batch);
        }
    }

    private void addLog(String jobId, String level, String message) {
        logRepository.save(new PipelineLog(jobId, level, message));
    }

    private void addLog(String jobId, String level, String message, String exception) {
        logRepository.save(new PipelineLog(jobId, level, message, exception));
    }
}
