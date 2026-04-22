package com.rag.service;

import com.rag.dto.KnowledgeBaseRequest;
import com.rag.dto.KnowledgeBaseResponse;
import com.rag.entity.Document;
import com.rag.entity.KnowledgeBase;
import com.rag.exception.KnowledgeBaseNotFoundException;
import com.rag.repository.DocumentRepository;
import com.rag.repository.KnowledgeBaseRepository;
import com.rag.repository.MilvusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final KnowledgeBaseRepository kbRepository;
    private final DocumentRepository documentRepository;

    @Autowired(required = false)
    private MilvusRepository milvusRepository;

    @Transactional
    public KnowledgeBaseResponse createKnowledgeBase(KnowledgeBaseRequest request) {
        KnowledgeBase kb = new KnowledgeBase();
        kb.setId("kb_" + UUID.randomUUID().toString().substring(0, 8));
        kb.setName(request.getName());
        kb.setDescription(request.getDescription());
        kb.setTopK(request.getTopK() != null ? request.getTopK() : 3);
        kb.setScoreThreshold(request.getScoreThreshold() != null ? request.getScoreThreshold() : 0.6);
        kb.setMilvusCollection("knowledge_chunks");
        kb.setDocumentCount(0);
        kb.setChunkCount(0);

        kbRepository.save(kb);
        log.info("Knowledge base created: {}", kb.getId());

        return toResponse(kb);
    }

    public List<KnowledgeBaseResponse> listKnowledgeBases() {
        return kbRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public KnowledgeBaseResponse getKnowledgeBase(String id) {
        KnowledgeBase kb = kbRepository.findById(id)
                .orElseThrow(() -> new KnowledgeBaseNotFoundException(id));
        return toResponseWithDocuments(kb);
    }

    @Transactional
    public KnowledgeBaseResponse updateKnowledgeBase(String id, KnowledgeBaseRequest request) {
        KnowledgeBase kb = kbRepository.findById(id)
                .orElseThrow(() -> new KnowledgeBaseNotFoundException(id));

        if (request.getTopK() != null) {
            kb.setTopK(request.getTopK());
        }
        if (request.getScoreThreshold() != null) {
            kb.setScoreThreshold(request.getScoreThreshold());
        }

        kbRepository.save(kb);
        log.info("Knowledge base updated: {}", id);
        return toResponse(kb);
    }

    @Transactional
    public void deleteKnowledgeBase(String id) {
        KnowledgeBase kb = kbRepository.findById(id)
                .orElseThrow(() -> new KnowledgeBaseNotFoundException(id));

        // Delete all documents and their vectors
        List<Document> documents = documentRepository.findByKbId(id);
        for (Document doc : documents) {
            if (milvusRepository != null) {
                milvusRepository.deleteByDocId(kb.getMilvusCollection(), doc.getId());
            }
        }
        documentRepository.deleteAll(documents);
        kbRepository.delete(kb);

        log.info("Knowledge base deleted: {}", id);
    }

    private KnowledgeBaseResponse toResponse(KnowledgeBase kb) {
        KnowledgeBaseResponse response = new KnowledgeBaseResponse();
        response.setId(kb.getId());
        response.setName(kb.getName());
        response.setDescription(kb.getDescription());
        response.setTopK(kb.getTopK());
        response.setScoreThreshold(kb.getScoreThreshold());
        response.setDocumentCount(kb.getDocumentCount());
        response.setChunkCount(kb.getChunkCount());
        response.setCreatedAt(kb.getCreatedAt());
        response.setUpdatedAt(kb.getUpdatedAt());
        return response;
    }

    private KnowledgeBaseResponse toResponseWithDocuments(KnowledgeBase kb) {
        KnowledgeBaseResponse response = toResponse(kb);
        List<KnowledgeBaseResponse.DocumentSummary> docSummaries = documentRepository.findByKbId(kb.getId())
                .stream()
                .map(doc -> {
                    KnowledgeBaseResponse.DocumentSummary summary = new KnowledgeBaseResponse.DocumentSummary();
                    summary.setId(doc.getId());
                    summary.setFileName(doc.getFileName());
                    summary.setFileSize(doc.getFileSize());
                    summary.setStatus(doc.getStatus());
                    summary.setCreatedAt(doc.getCreatedAt());
                    return summary;
                })
                .collect(Collectors.toList());
        response.setDocuments(docSummaries);
        return response;
    }
}
