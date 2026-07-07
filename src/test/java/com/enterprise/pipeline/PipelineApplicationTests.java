package com.enterprise.pipeline;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.enterprise.pipeline.security.JwtUtil;

/**
 * Smoke test: verifies the full Spring application context wires up successfully
 * (all beans, JPA, security, async, scheduling) using the default H2 profile.
 */
@SpringBootTest
class PipelineApplicationTests {

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void contextLoads() {
        // If the context fails to start, this test fails — catching wiring/config regressions.
        assertNotNull(jwtUtil, "JwtUtil bean should be available once the context loads");
    }
}
