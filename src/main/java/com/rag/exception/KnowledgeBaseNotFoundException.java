package com.rag.exception;

public class KnowledgeBaseNotFoundException extends RuntimeException {
    public KnowledgeBaseNotFoundException(String id) {
        super("知识库不存在: " + id);
    }
}
