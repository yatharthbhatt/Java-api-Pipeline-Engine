package com.enterprise.pipeline.controller;

import com.enterprise.pipeline.model.DynamicEndpoint;
import com.enterprise.pipeline.model.PipelineConfig;
import com.enterprise.pipeline.repository.DynamicEndpointRepository;
import com.enterprise.pipeline.repository.PipelineConfigRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Admin-only controller for managing dynamic API endpoint registrations.
 * Allows creating/updating/deleting endpoints and linking them to pipelines.
 */
@RestController
@RequestMapping("/api/endpoints")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Dynamic Endpoint Registry", description = "Admin: Register/manage dynamic API endpoints linked to pipelines")
public class EndpointRegistryController {

    private final DynamicEndpointRepository endpointRepository;
    private final PipelineConfigRepository pipelineConfigRepository;

    public EndpointRegistryController(DynamicEndpointRepository endpointRepository,
                                      PipelineConfigRepository pipelineConfigRepository) {
        this.endpointRepository = endpointRepository;
        this.pipelineConfigRepository = pipelineConfigRepository;
    }

    @PostMapping
    @Operation(summary = "Register a new dynamic endpoint")
    public ResponseEntity<?> createEndpoint(@RequestBody Map<String, Object> request) {
        String path = (String) request.get("path");
        String httpMethod = (String) request.get("httpMethod");
        String description = (String) request.get("description");
        Long pipelineId = request.get("pipelineId") != null
                ? Long.valueOf(request.get("pipelineId").toString()) : null;

        if (path == null || httpMethod == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "path and httpMethod are required"));
        }

        if (endpointRepository.findByPathAndHttpMethod(path, httpMethod.toUpperCase()).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Endpoint already exists for " + httpMethod + " " + path));
        }

        PipelineConfig pipeline = null;
        if (pipelineId != null) {
            Optional<PipelineConfig> configOpt = pipelineConfigRepository.findById(pipelineId);
            if (configOpt.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Pipeline config with id " + pipelineId + " not found"));
            }
            pipeline = configOpt.get();
        }

        DynamicEndpoint endpoint = new DynamicEndpoint(path, httpMethod.toUpperCase(), description, pipeline);
        endpointRepository.save(endpoint);

        return ResponseEntity.status(HttpStatus.CREATED).body(endpoint);
    }

    @GetMapping
    @Operation(summary = "List all registered dynamic endpoints")
    public ResponseEntity<List<DynamicEndpoint>> listEndpoints() {
        return ResponseEntity.ok(endpointRepository.findAll());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a dynamic endpoint")
    public ResponseEntity<?> deleteEndpoint(@PathVariable("id") Long id) {
        if (!endpointRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        endpointRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Endpoint deleted"));
    }

    @PutMapping("/{id}/toggle")
    @Operation(summary = "Toggle endpoint active/inactive")
    public ResponseEntity<?> toggleEndpoint(@PathVariable("id") Long id) {
        Optional<DynamicEndpoint> endpointOpt = endpointRepository.findById(id);
        if (endpointOpt.isEmpty()) return ResponseEntity.notFound().build();

        DynamicEndpoint endpoint = endpointOpt.get();
        endpoint.setActive(!endpoint.isActive());
        endpointRepository.save(endpoint);

        return ResponseEntity.ok(Map.of("message", "Endpoint " + (endpoint.isActive() ? "activated" : "deactivated")));
    }
}
