package com.enterprise.pipeline.repository;

import com.enterprise.pipeline.model.DynamicEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DynamicEndpointRepository extends JpaRepository<DynamicEndpoint, Long> {
    Optional<DynamicEndpoint> findByPathAndHttpMethod(String path, String httpMethod);
    List<DynamicEndpoint> findByActiveTrue();
}
