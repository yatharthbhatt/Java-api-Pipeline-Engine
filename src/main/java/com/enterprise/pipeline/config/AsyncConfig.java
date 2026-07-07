package com.enterprise.pipeline.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configures the thread pool for asynchronous pipeline execution.
 * Uses Java Executor Service Framework as specified in the architecture.
 */
@Configuration
public class AsyncConfig {

    @Value("${pipeline.thread-pool.core-size:4}")
    private int corePoolSize;

    @Value("${pipeline.thread-pool.max-size:8}")
    private int maxPoolSize;

    @Value("${pipeline.thread-pool.queue-capacity:100}")
    private int queueCapacity;

    @Bean(name = "pipelineTaskExecutor")
    public Executor pipelineTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("pipeline-worker-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
