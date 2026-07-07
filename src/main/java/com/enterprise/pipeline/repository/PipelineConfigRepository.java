package com.enterprise.pipeline.repository;

import com.enterprise.pipeline.model.PipelineConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PipelineConfigRepository extends JpaRepository<PipelineConfig, Long> {
    Optional<PipelineConfig> findByName(String name);
    List<PipelineConfig> findBySchedulingEnabledTrue();
    List<PipelineConfig> findByActiveTrue();
}
