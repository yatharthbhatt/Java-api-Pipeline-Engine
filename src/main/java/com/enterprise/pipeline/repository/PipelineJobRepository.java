package com.enterprise.pipeline.repository;

import com.enterprise.pipeline.model.JobStatus;
import com.enterprise.pipeline.model.PipelineJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PipelineJobRepository extends JpaRepository<PipelineJob, Long> {
    Optional<PipelineJob> findByJobId(String jobId);
    List<PipelineJob> findByStatus(JobStatus status);
    List<PipelineJob> findTop20ByOrderByCreatedAtDesc();

    @Query("SELECT COUNT(j) FROM PipelineJob j WHERE j.status = :status")
    long countByStatus(@Param("status") JobStatus status);

    @Query("SELECT COUNT(j) FROM PipelineJob j WHERE j.createdAt >= :since")
    long countJobsSince(@Param("since") LocalDateTime since);

    List<PipelineJob> findByStatusIn(List<JobStatus> statuses);
}
