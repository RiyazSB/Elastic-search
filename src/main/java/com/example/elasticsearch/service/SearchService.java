package com.example.elasticsearch.service;

import com.example.elasticsearch.model.PdfMetadata;
import com.example.elasticsearch.repository.PdfMetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SearchService {

    private final ElasticsearchOperations elasticsearchOperations;
    private final PdfMetadataRepository repository;

    /**
     * Search PDF metadata across all text fields using a multi-match query.
     *
     * @param query the search query string
     * @return list of matching PdfMetadata records
     */
    public List<PdfMetadata> search(String query) {
        log.info("Searching for: {}", query);

        NativeQuery searchQuery = NativeQuery.builder()
                .withQuery(q -> q
                        .multiMatch(mm -> mm
                                .query(query)
                                .fields("fileName", "title", "author", "subject", "keywords", "creator", "producer")
                                .fuzziness("AUTO")
                        )
                )
                .build();

        SearchHits<PdfMetadata> searchHits = elasticsearchOperations.search(searchQuery, PdfMetadata.class);

        List<PdfMetadata> results = searchHits.getSearchHits().stream()
                .map(SearchHit::getContent)
                .collect(Collectors.toList());

        log.info("Found {} results for query: {}", results.size(), query);
        return results;
    }
}

