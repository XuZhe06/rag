package com.rag.entity;

import javax.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "knowledge_base")
public class KnowledgeBase {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "name", nullable = false, length = 256)
    private String name;

    @Column(name = "description", length = 1024)
    private String description;

    @Column(name = "top_k")
    private Integer topK = 3;

    @Column(name = "score_threshold")
    private Double scoreThreshold = 0.6;

    @Column(name = "milvus_collection", nullable = false, length = 128)
    private String milvusCollection;

    @Column(name = "document_count")
    private Integer documentCount = 0;

    @Column(name = "chunk_count")
    private Integer chunkCount = 0;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
