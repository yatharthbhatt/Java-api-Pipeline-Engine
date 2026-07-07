package com.enterprise.pipeline.controller;

import com.enterprise.pipeline.model.SystemLog;
import com.enterprise.pipeline.repository.SystemLogRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/logs")
@Tag(name = "System Logs", description = "Query centralized system logs")
public class LogController {

    private final SystemLogRepository systemLogRepository;

    public LogController(SystemLogRepository systemLogRepository) {
        this.systemLogRepository = systemLogRepository;
    }

    @GetMapping
    @Operation(summary = "Get recent system logs")
    public ResponseEntity<List<SystemLog>> getRecentLogs() {
        return ResponseEntity.ok(systemLogRepository.findTop200ByOrderByTimestampDesc());
    }

    @GetMapping("/level/{level}")
    @Operation(summary = "Get logs filtered by level (INFO, WARN, ERROR)")
    public ResponseEntity<List<SystemLog>> getLogsByLevel(@PathVariable("level") String level,
                                                          @RequestParam(name = "hoursBack", defaultValue = "24") int hoursBack) {
        LocalDateTime since = LocalDateTime.now().minusHours(hoursBack);
        return ResponseEntity.ok(
                systemLogRepository.findByLevelAndTimestampAfterOrderByTimestampDesc(level.toUpperCase(), since));
    }

    @GetMapping("/recent")
    @Operation(summary = "Get logs from the last N minutes")
    public ResponseEntity<List<SystemLog>> getRecentSystemLogs(@RequestParam(name = "minutes", defaultValue = "5") int minutes) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(minutes);
        return ResponseEntity.ok(systemLogRepository.findRecentLogs(since));
    }
}
