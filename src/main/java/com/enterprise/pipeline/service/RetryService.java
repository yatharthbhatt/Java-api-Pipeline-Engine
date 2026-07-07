package com.enterprise.pipeline.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.concurrent.Callable;
import java.util.concurrent.TimeoutException;

/**
 * Implements exponential backoff retry logic for pipeline stages.
 * Retries up to 3 times on TimeoutException or DataAccessException.
 */
@Service
public class RetryService {

    private static final Logger log = LoggerFactory.getLogger(RetryService.class);
    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_DELAY_MS = 1000;

    /**
     * Execute a callable with exponential backoff retry.
     *
     * @param taskName name of the task (for logging)
     * @param callable the operation to execute
     * @return the result of the callable
     */
    public <T> T executeWithRetry(String taskName, Callable<T> callable) throws Exception {
        int attempt = 0;
        long delay = INITIAL_DELAY_MS;

        while (true) {
            try {
                attempt++;
                log.info("Executing '{}' — attempt {}/{}", taskName, attempt, MAX_RETRIES);
                return callable.call();
            } catch (TimeoutException | DataAccessException e) {
                if (attempt >= MAX_RETRIES) {
                    log.error("Task '{}' failed after {} retries. Giving up.", taskName, MAX_RETRIES);
                    throw e;
                }
                log.warn("Task '{}' failed on attempt {}. Retrying in {}ms... Error: {}",
                        taskName, attempt, delay, e.getMessage());
                Thread.sleep(delay);
                delay *= 2; // Exponential backoff
            }
        }
    }

    /**
     * Execute a runnable with exponential backoff retry.
     */
    public void executeWithRetry(String taskName, Runnable runnable) throws Exception {
        executeWithRetry(taskName, () -> {
            runnable.run();
            return null;
        });
    }
}
