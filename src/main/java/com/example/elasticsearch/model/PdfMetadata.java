package com.example.elasticsearch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "pdf-metadata")
public class PdfMetadata {

    @Id
    private String id;

    @Field(type = FieldType.Text)
    private String fileName;

    @Field(type = FieldType.Keyword)
    private String s3Key;

    @Field(type = FieldType.Keyword)
    private String s3Bucket;

    @Field(type = FieldType.Text)
    private String title;

    @Field(type = FieldType.Text)
    private String author;

    @Field(type = FieldType.Text)
    private String subject;

    @Field(type = FieldType.Text)
    private String keywords;

    @Field(type = FieldType.Text)
    private String creator;

    @Field(type = FieldType.Text)
    private String producer;

    @Field(type = FieldType.Integer)
    private int pageCount;

    @Field(type = FieldType.Long)
    private long fileSizeBytes;

    @Field(type = FieldType.Date)
    private Instant pdfCreationDate;

    @Field(type = FieldType.Date)
    private Instant pdfModificationDate;

    @Field(type = FieldType.Date)
    private Instant s3LastModified;

    @Field(type = FieldType.Date)
    private Instant ingestedAt;
}

