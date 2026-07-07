package com.enterprise.pipeline.service;

import com.enterprise.pipeline.model.*;
import com.enterprise.pipeline.repository.PipelineConfigRepository;
import com.enterprise.pipeline.repository.PipelineJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.util.*;
import java.util.concurrent.ScheduledFuture;

/**
 * Pipeline scheduler service.
 * On startup, reads all pipeline configs with cron expressions and
 * registers them with Spring's TaskScheduler. Supports dynamic add/remove.
 */
@Service
public class PipelineScheduler {

    private static final Logger log = LoggerFactory.getLogger(PipelineScheduler.class);

    private final PipelineConfigRepository configRepository;
    private final PipelineJobRepository jobRepository;
    private final PipelineExecutor pipelineExecutor;
    private final TaskScheduler taskScheduler;

    private final Map<Long, ScheduledFuture<?>> scheduledTasks = new HashMap<>();

    public PipelineScheduler(PipelineConfigRepository configRepository,
                             PipelineJobRepository jobRepository,
                             PipelineExecutor pipelineExecutor,
                             TaskScheduler taskScheduler) {
        this.configRepository = configRepository;
        this.jobRepository = jobRepository;
        this.pipelineExecutor = pipelineExecutor;
        this.taskScheduler = taskScheduler;
    }

    @PostConstruct
    public void initScheduledPipelines() {
        List<PipelineConfig> scheduled = configRepository.findBySchedulingEnabledTrue();
        log.info("Initializing {} scheduled pipelines", scheduled.size());

        for (PipelineConfig config : scheduled) {
            scheduleTask(config);
        }
    }

    public void scheduleTask(PipelineConfig config) {
        if (config.getCronExpression() == null || config.getCronExpression().isEmpty()) {
            log.warn("Pipeline '{}' has scheduling enabled but no cron expression", config.getName());
            return;
        }

        // Cancel existing schedule if any
        cancelTask(config.getId());

        ScheduledFuture<?> future = taskScheduler.schedule(() -> {
            log.info("Cron trigger firing for pipeline: {}", config.getName());
            String jobId = UUID.randomUUID().toString();
            PipelineJob job = new PipelineJob(jobId, config, "SCHEDULER");
            jobRepository.save(job);

            // Execute with empty stream (scheduled jobs typically fetch their own data)
            pipelineExecutor.executePipeline(job, new ByteArrayInputStream("header\nvalue".getBytes()));
        }, new CronTrigger(config.getCronExpression()));

        scheduledTasks.put(config.getId(), future);
        log.info("Scheduled pipeline '{}' with cron: {}", config.getName(), config.getCronExpression());
    }

    public void cancelTask(Long configId) {
        ScheduledFuture<?> existing = scheduledTasks.get(configId);
        if (existing != null) {
            existing.cancel(false);
            scheduledTasks.remove(configId);
            log.info("Cancelled scheduled task for pipeline config {}", configId);
        }
    }

    public boolean isScheduled(Long configId) {
        return scheduledTasks.containsKey(configId);
    }
}
