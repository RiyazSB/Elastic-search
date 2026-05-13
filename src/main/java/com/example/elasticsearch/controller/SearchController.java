package com.example.elasticsearch.controller;

import com.example.elasticsearch.model.PdfMetadata;
import com.example.elasticsearch.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    /**
     * GET /search?query=some+text
     * Searches PDF metadata in Elasticsearch and returns matching results.
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> search(@RequestParam String query) {
        List<PdfMetadata> results = searchService.search(query);
        return ResponseEntity.ok(Map.of(
                "query", query,
                "totalResults", results.size(),
                "results", results
        ));
    }
}

