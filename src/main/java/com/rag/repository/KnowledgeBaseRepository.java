package com.rag.repository;

import com.rag.entity.KnowledgeBase;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnowledgeBaseRepository extends JpaRepository<KnowledgeBase, String> {

    boolean existsByName(String name);
}
