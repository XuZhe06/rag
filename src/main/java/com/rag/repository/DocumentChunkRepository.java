package com.rag.repository;

import com.rag.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    List<DocumentChunk> findByDocId(String docId);

    void deleteByDocId(String docId);

    void deleteByKbId(String kbId);

    long countByKbId(String kbId);
}
