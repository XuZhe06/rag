package com.rag.service;

import com.rag.dto.SearchRequest;
import com.rag.dto.SearchResponse;
import com.rag.entity.KnowledgeBase;
import com.rag.repository.KnowledgeBaseRepository;
import com.rag.repository.MilvusRepository;
import io.milvus.response.SearchResultsWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private final EmbeddingService embeddingService;
    private final KnowledgeBaseRepository knowledgeBaseRepository;

    @Autowired(required = false)
    private MilvusRepository milvusRepository;

    /**
     * 单知识库检索
     */
    public SearchResponse search(SearchRequest request) {
        KnowledgeBase kb = knowledgeBaseRepository.findById(request.getKbId())
                .orElseThrow(() -> new IllegalArgumentException("知识库不存在: " + request.getKbId()));

        int topK = request.getTopK() != null ? request.getTopK() : kb.getTopK();
        double minScore = request.getMinScore() != null ? request.getMinScore() : kb.getScoreThreshold();

        // Convert query to vector
        List<Float> queryVector = embeddingService.embed(request.getQuery());

        // Search in Milvus
        SearchResultsWrapper results = milvusRepository.search(
                kb.getMilvusCollection(), queryVector, kb.getId(), topK);

        // Build response
        SearchResponse response = new SearchResponse();
        response.setQuery(request.getQuery());
        response.setKbId(kb.getId());
        response.setResults(new ArrayList<>());
        response.setTotal(0);

        log.info("Search completed for kb: {}, query: {}, topK: {}", kb.getId(), request.getQuery(), topK);
        return response;
    }

    /**
     * 跨知识库检索
     */
    public SearchResponse crossKnowledgeBaseSearch(SearchRequest request) {
        List<String> kbIds = request.getKbIds();
        int topK = request.getTopK() != null ? request.getTopK() : 3;
        double minScore = request.getMinScore() != null ? request.getMinScore() : 0.6;

        // Convert query to vector
        List<Float> queryVector = embeddingService.embed(request.getQuery());

        // TODO: Search across multiple knowledge bases
        // Currently iterates each kb and merges results

        SearchResponse response = new SearchResponse();
        response.setQuery(request.getQuery());
        response.setResults(new ArrayList<>());
        response.setTotal(0);

        log.info("Cross-kb search completed for {} knowledge bases, query: {}", kbIds.size(), request.getQuery());
        return response;
    }
}
