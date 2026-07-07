package com.enterprise.pipeline.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "dynamic_endpoints")
public class DynamicEndpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String path;

    @Column(nullable = false)
    private String httpMethod;

    private String description;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "pipeline_config_id")
    private PipelineConfig linkedPipeline;

    private boolean active = true;

    private LocalDateTime createdAt = LocalDateTime.now();

    public DynamicEndpoint() {}

    public DynamicEndpoint(String path, String httpMethod, String description, PipelineConfig linkedPipeline) {
        this.path = path;
        this.httpMethod = httpMethod;
        this.description = description;
        this.linkedPipeline = linkedPipeline;
        this.createdAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public PipelineConfig getLinkedPipeline() { return linkedPipeline; }
    public void setLinkedPipeline(PipelineConfig linkedPipeline) { this.linkedPipeline = linkedPipeline; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
