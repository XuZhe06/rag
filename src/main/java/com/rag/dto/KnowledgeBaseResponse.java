package com.rag.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class KnowledgeBaseResponse {
    private String id;
    private String name;
    private String description;
    private Integer topK;
    private Double scoreThreshold;
    private Integer documentCount;
    private Integer chunkCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<DocumentSummary> documents;

    @Data
    public static class DocumentSummary {
        private String id;
        private String fileName;
        private Long fileSize;
        private String status;
        private LocalDateTime createdAt;
    }
}
