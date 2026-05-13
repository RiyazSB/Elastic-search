package com.example.elasticsearch.repository;

import com.example.elasticsearch.model.PdfMetadata;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PdfMetadataRepository extends ElasticsearchRepository<PdfMetadata, String> {

    Optional<PdfMetadata> findByS3BucketAndS3Key(String s3Bucket, String s3Key);
}

