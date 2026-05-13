package com.example.elasticsearch.controller;

import com.example.elasticsearch.model.PdfMetadata;
import com.example.elasticsearch.scheduler.IngestionScheduler;
import com.example.elasticsearch.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class IngestionController {

    private final IngestionService ingestionService;
    private final IngestionScheduler ingestionScheduler;

    /**
     * GET /ingest?sourcePath=some/s3/prefix
     * Triggers ingestion of all PDF files under the specified S3 prefix.
     */
    @GetMapping("/ingest")
    public ResponseEntity<Map<String, Object>> ingest(@RequestParam String sourcePath) {
        List<PdfMetadata> ingested = ingestionService.ingestFromPath(sourcePath);
        return ResponseEntity.ok(Map.of(
                "sourcePath", sourcePath,
                "filesIngested", ingested.size(),
                "files", ingested.stream().map(PdfMetadata::getFileName).toList()
        ));
    }

    /**
     * GET /scheduler/status
     * Returns the current scheduler status.
     */
    @GetMapping("/scheduler/status")
    public ResponseEntity<Map<String, Object>> schedulerStatus() {
        return ResponseEntity.ok(Map.of(
                "schedulerEnabled", ingestionScheduler.isEnabled()
        ));
    }

    /**
     * GET /scheduler/toggle
     * Toggles the scheduler on/off. Returns the new state.
     */
    @GetMapping("/scheduler/toggle")
    public ResponseEntity<Map<String, Object>> toggleScheduler() {
        boolean wasEnabled = ingestionScheduler.isEnabled();
        ingestionScheduler.setEnabled(!wasEnabled);
        return ResponseEntity.ok(Map.of(
                "previousState", wasEnabled ? "ENABLED" : "DISABLED",
                "currentState", ingestionScheduler.isEnabled() ? "ENABLED" : "DISABLED"
        ));
    }

    /**
     * GET /scheduler/enable?enabled=true|false
     * Explicitly enable or disable the scheduler.
     */
    @GetMapping("/scheduler/enable")
    public ResponseEntity<Map<String, Object>> setScheduler(@RequestParam boolean enabled) {
        ingestionScheduler.setEnabled(enabled);
        return ResponseEntity.ok(Map.of(
                "schedulerEnabled", ingestionScheduler.isEnabled()
        ));
    }
}

