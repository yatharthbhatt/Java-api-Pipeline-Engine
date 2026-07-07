package com.enterprise.pipeline.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pipeline_logs")
public class PipelineLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String jobId;

    @Column(nullable = false)
    private String level;

    @Column(length = 4000, nullable = false)
    private String message;

    @Column(length = 8000)
    private String exception;

    private LocalDateTime timestamp = LocalDateTime.now();

    public PipelineLog() {}

    public PipelineLog(String jobId, String level, String message) {
        this.jobId = jobId;
        this.level = level;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    public PipelineLog(String jobId, String level, String message, String exception) {
        this(jobId, level, message);
        this.exception = exception;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getException() { return exception; }
    public void setException(String exception) { this.exception = exception; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
