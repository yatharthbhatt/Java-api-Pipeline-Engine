package com.enterprise.pipeline.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "system_logs")
public class SystemLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String level;

    @Column(nullable = false)
    private String logger;

    private String thread;

    @Column(length = 4000, nullable = false)
    private String message;

    @Column(length = 8000)
    private String exception;

    private LocalDateTime timestamp = LocalDateTime.now();

    public SystemLog() {}

    public SystemLog(String level, String logger, String thread, String message, String exception) {
        this.level = level;
        this.logger = logger;
        this.thread = thread;
        this.message = message;
        this.exception = exception;
        this.timestamp = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getLogger() { return logger; }
    public void setLogger(String logger) { this.logger = logger; }

    public String getThread() { return thread; }
    public void setThread(String thread) { this.thread = thread; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getException() { return exception; }
    public void setException(String exception) { this.exception = exception; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
