package com.enterprise.pipeline.repository;

import com.enterprise.pipeline.model.PipelineLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PipelineLogRepository extends JpaRepository<PipelineLog, Long> {
    List<PipelineLog> findByJobIdOrderByTimestampAsc(String jobId);
    List<PipelineLog> findTop100ByOrderByTimestampDesc();
}
