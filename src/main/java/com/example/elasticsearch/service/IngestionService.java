package com.example.elasticsearch.service;

import com.example.elasticsearch.model.PdfMetadata;
import com.example.elasticsearch.repository.PdfMetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class IngestionService {

    private final S3Client s3Client;
    private final PdfMetadataRepository repository;

    @Value("${aws.s3.bucket}")
    private String defaultBucket;

    /**
     * Ingest all PDF files from a given S3 prefix path.
     *
     * @param sourcePath the S3 prefix (folder path) to scan for PDFs
     * @return list of ingested PdfMetadata records
     */
    public List<PdfMetadata> ingestFromPath(String sourcePath) {
        return ingestFromPath(sourcePath, null);
    }

    /**
     * Ingest PDF files from a given S3 prefix, optionally filtering by last-modified since a given time.
     *
     * @param sourcePath the S3 prefix (folder path) to scan for PDFs
     * @param since      only ingest files modified after this instant (null = ingest all)
     * @return list of ingested PdfMetadata records
     */
    public List<PdfMetadata> ingestFromPath(String sourcePath, Instant since) {
        log.info("Starting ingestion from s3://{}/{} (since={})", defaultBucket, sourcePath, since);

        List<PdfMetadata> ingested = new ArrayList<>();
        String prefix = sourcePath.endsWith("/") ? sourcePath : sourcePath + "/";

        ListObjectsV2Request.Builder requestBuilder = ListObjectsV2Request.builder()
                .bucket(defaultBucket)
                .prefix(prefix);

        ListObjectsV2Response response;
        do {
            response = s3Client.listObjectsV2(requestBuilder.build());

            for (S3Object s3Object : response.contents()) {
                String key = s3Object.key();

                // Only process PDF files
                if (!key.toLowerCase().endsWith(".pdf")) {
                    continue;
                }

                // Filter by last-modified if 'since' is provided
                if (since != null && s3Object.lastModified().isBefore(since)) {
                    continue;
                }

                try {
                    PdfMetadata metadata = processS3Object(s3Object);
                    if (metadata != null) {
                        ingested.add(metadata);
                    }
                } catch (Exception e) {
                    log.error("Failed to process s3://{}/{}: {}", defaultBucket, key, e.getMessage(), e);
                }
            }

            requestBuilder.continuationToken(response.nextContinuationToken());
        } while (response.isTruncated());

        log.info("Ingestion complete. Processed {} PDF files from s3://{}/{}", ingested.size(), defaultBucket, sourcePath);
        return ingested;
    }

    /**
     * Ingest all new files added in the last specified number of minutes across the entire bucket.
     */
    public List<PdfMetadata> ingestRecentFiles(int minutesAgo) {
        Instant since = Instant.now().minus(minutesAgo, ChronoUnit.MINUTES);
        return ingestFromPath("", since);
    }

    private PdfMetadata processS3Object(S3Object s3Object) throws IOException {
        String key = s3Object.key();
        log.debug("Processing: s3://{}/{}", defaultBucket, key);

        // Download the PDF to a temp file
        Path tempFile = Files.createTempFile("pdf-ingest-", ".pdf");
        try {
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(defaultBucket)
                    .key(key)
                    .build();

            try (ResponseInputStream<GetObjectResponse> s3InputStream = s3Client.getObject(getRequest)) {
                Files.copy(s3InputStream, tempFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

            // Extract PDF metadata using PDFBox
            try (PDDocument document = Loader.loadPDF(tempFile.toFile())) {
                PDDocumentInformation info = document.getDocumentInformation();

                PdfMetadata metadata = PdfMetadata.builder()
                        .id(defaultBucket + "/" + key) // unique ID based on bucket+key
                        .fileName(extractFileName(key))
                        .s3Key(key)
                        .s3Bucket(defaultBucket)
                        .title(info.getTitle())
                        .author(info.getAuthor())
                        .subject(info.getSubject())
                        .keywords(info.getKeywords())
                        .creator(info.getCreator())
                        .producer(info.getProducer())
                        .pageCount(document.getNumberOfPages())
                        .fileSizeBytes(s3Object.size())
                        .pdfCreationDate(toInstant(info.getCreationDate()))
                        .pdfModificationDate(toInstant(info.getModificationDate()))
                        .s3LastModified(s3Object.lastModified())
                        .ingestedAt(Instant.now())
                        .build();

                repository.save(metadata);
                log.info("Ingested metadata for: {}", key);
                return metadata;
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private String extractFileName(String key) {
        int lastSlash = key.lastIndexOf('/');
        return lastSlash >= 0 ? key.substring(lastSlash + 1) : key;
    }

    private Instant toInstant(Calendar calendar) {
        if (calendar == null) return null;
        return calendar.toInstant();
    }
}

