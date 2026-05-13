package com.example.elasticsearch.scheduler;

import com.example.elasticsearch.model.PdfMetadata;
import com.example.elasticsearch.service.IngestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@Slf4j
public class IngestionScheduler {

    private final IngestionService ingestionService;
    private final AtomicBoolean enabled;

    public IngestionScheduler(IngestionService ingestionService,
                              @Value("${scheduler.enabled:true}") boolean schedulerEnabled) {
        this.ingestionService = ingestionService;
        this.enabled = new AtomicBoolean(schedulerEnabled);
        log.info("Ingestion scheduler initialized. Enabled: {}", schedulerEnabled);
    }

    /**
     * Runs every hour. Checks for new/modified PDF files in the last 65 minutes
     * (5-minute overlap to avoid missing files near the boundary).
     */
    @Scheduled(fixedRate = 3600000)
    public void scheduledIngestion() {
        if (!enabled.get()) {
            log.info("Scheduled ingestion is DISABLED. Skipping.");
            return;
        }

        log.info("Scheduled ingestion triggered. Scanning for files modified in the last 65 minutes.");
        try {
            List<PdfMetadata> ingested = ingestionService.ingestRecentFiles(65);
            log.info("Scheduled ingestion complete. Ingested {} new/updated files.", ingested.size());
        } catch (Exception e) {
            log.error("Scheduled ingestion failed: {}", e.getMessage(), e);
        }
    }

    public boolean isEnabled() {
        return enabled.get();
    }

    public void setEnabled(boolean value) {
        enabled.set(value);
        log.info("Scheduler has been {}", value ? "ENABLED" : "DISABLED");
    }
}
