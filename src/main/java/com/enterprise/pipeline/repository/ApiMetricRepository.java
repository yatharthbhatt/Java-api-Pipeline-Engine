package com.enterprise.pipeline.repository;

import com.enterprise.pipeline.model.ApiMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ApiMetricRepository extends JpaRepository<ApiMetric, Long> {

    @Query("SELECT COUNT(m) FROM ApiMetric m WHERE m.timestamp >= :since")
    long countRequestsSince(@Param("since") LocalDateTime since);

    @Query("SELECT FUNCTION('HOUR', m.timestamp) as hr, COUNT(m) FROM ApiMetric m WHERE m.timestamp >= :since GROUP BY FUNCTION('HOUR', m.timestamp) ORDER BY hr")
    List<Object[]> countRequestsPerHourSince(@Param("since") LocalDateTime since);

    List<ApiMetric> findTop100ByOrderByTimestampDesc();
}
