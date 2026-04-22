package com.rag.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocumentResponse {
    private String id;
    private String fileName;
    private Long fileSize;
    private String kbId;
    private String status;
    private Integer progress;
    private Integer chunkCount;
    private String errorMessage;
    private LocalDateTime createdAt;
}
