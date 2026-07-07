package com.enterprise.pipeline.repository;

import com.enterprise.pipeline.model.SystemLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SystemLogRepository extends JpaRepository<SystemLog, Long> {
    List<SystemLog> findTop200ByOrderByTimestampDesc();
    List<SystemLog> findByLevelAndTimestampAfterOrderByTimestampDesc(String level, LocalDateTime after);

    @Query("SELECT s FROM SystemLog s WHERE s.timestamp >= :since ORDER BY s.timestamp DESC")
    List<SystemLog> findRecentLogs(@Param("since") LocalDateTime since);
}
