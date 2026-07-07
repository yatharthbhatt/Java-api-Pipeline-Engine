package com.enterprise.pipeline.controller;

import com.enterprise.pipeline.model.DynamicEndpoint;
import com.enterprise.pipeline.model.PipelineJob;
import com.enterprise.pipeline.repository.DynamicEndpointRepository;
import com.enterprise.pipeline.repository.PipelineJobRepository;
import com.enterprise.pipeline.service.PipelineExecutor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayInputStream;
import java.util.*;

/**
 * Dynamic router that catches all requests to /api/dynamic/** and routes them
 * to the appropriate pipeline based on the registered dynamic endpoints.
 */
@RestController
@RequestMapping("/api/dynamic")
@Tag(name = "Dynamic Router", description = "Routes requests to dynamically registered pipelines")
public class DynamicRouterController {

    private static final Logger log = LoggerFactory.getLogger(DynamicRouterController.class);

    private final DynamicEndpointRepository endpointRepository;
    private final PipelineJobRepository jobRepository;
    private final PipelineExecutor pipelineExecutor;

    public DynamicRouterController(DynamicEndpointRepository endpointRepository,
                                   PipelineJobRepository jobRepository,
                                   PipelineExecutor pipelineExecutor) {
        this.endpointRepository = endpointRepository;
        this.jobRepository = jobRepository;
        this.pipelineExecutor = pipelineExecutor;
    }

    @RequestMapping(value = "/**", method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE})
    @Operation(summary = "Dynamic endpoint router", description = "Routes to registered pipeline based on path and method")
    public ResponseEntity<?> handleDynamicRequest(HttpServletRequest request,
                                                  @RequestBody(required = false) String body,
                                                  Authentication auth) {
        String path = request.getRequestURI().replace("/api/dynamic", "");
        String method = request.getMethod();

        log.info("Dynamic request: {} {}", method, path);

        Optional<DynamicEndpoint> endpointOpt = endpointRepository.findByPathAndHttpMethod(path, method);
        if (endpointOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No dynamic endpoint registered for " + method + " " + path));
        }

        DynamicEndpoint endpoint = endpointOpt.get();
        if (!endpoint.isActive()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Endpoint is currently inactive"));
        }

        if (endpoint.getLinkedPipeline() == null) {
            return ResponseEntity.ok(Map.of("message", "Endpoint hit: " + path, "method", method,
                    "description", endpoint.getDescription()));
        }

        // Trigger the linked pipeline
        String jobId = UUID.randomUUID().toString();
        String username = auth != null ? auth.getName() : "anonymous";
        PipelineJob job = new PipelineJob(jobId, endpoint.getLinkedPipeline(), username);
        jobRepository.save(job);

        byte[] inputData = body != null ? body.getBytes() : "header\nvalue".getBytes();
        pipelineExecutor.executePipeline(job, new ByteArrayInputStream(inputData));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "ACCEPTED");
        response.put("jobId", jobId);
        response.put("endpoint", path);
        response.put("pipeline", endpoint.getLinkedPipeline().getName());
        response.put("message", "Pipeline triggered via dynamic endpoint");

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
