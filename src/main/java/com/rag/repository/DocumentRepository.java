package com.rag.repository;

import com.rag.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, String> {

    List<Document> findByKbId(String kbId);

    List<Document> findByKbIdAndStatus(String kbId, String status);

    long countByKbId(String kbId);
}
