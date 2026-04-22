package com.rag.entity;

import javax.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "document_chunk", indexes = {
        @Index(name = "idx_doc_id", columnList = "doc_id"),
        @Index(name = "idx_kb_id", columnList = "kb_id")
})
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "doc_id", nullable = false, length = 64)
    private String docId;

    @Column(name = "kb_id", nullable = false, length = 64)
    private String kbId;

    @Column(name = "milvus_id", nullable = false)
    private Long milvusId;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "chunk_index", nullable = false)
    private Integer chunkIndex;

    @Column(name = "embedding_dimension")
    private Integer embeddingDimension = 768;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
