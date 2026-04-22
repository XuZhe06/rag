package com.rag.controller;

import com.rag.dto.ApiResponse;
import com.rag.dto.KnowledgeBaseRequest;
import com.rag.dto.KnowledgeBaseResponse;
import com.rag.service.KnowledgeService;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @PostMapping
    public ApiResponse<KnowledgeBaseResponse> createKnowledgeBase(
            @Valid @RequestBody KnowledgeBaseRequest request) {
        KnowledgeBaseResponse response = knowledgeService.createKnowledgeBase(request);
        return ApiResponse.success(response);
    }

    @GetMapping
    public ApiResponse<List<KnowledgeBaseResponse>> listKnowledgeBases() {
        List<KnowledgeBaseResponse> list = knowledgeService.listKnowledgeBases();
        return ApiResponse.success(list);
    }

    @GetMapping("/{id}")
    public ApiResponse<KnowledgeBaseResponse> getKnowledgeBase(@PathVariable String id) {
        KnowledgeBaseResponse response = knowledgeService.getKnowledgeBase(id);
        return ApiResponse.success(response);
    }

    @PutMapping("/{id}")
    public ApiResponse<KnowledgeBaseResponse> updateKnowledgeBase(
            @PathVariable String id,
            @Valid @RequestBody KnowledgeBaseRequest request) {
        KnowledgeBaseResponse response = knowledgeService.updateKnowledgeBase(id, request);
        return ApiResponse.success(response);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteKnowledgeBase(@PathVariable String id) {
        knowledgeService.deleteKnowledgeBase(id);
        return ApiResponse.success(null, "知识库及其相关文档已删除");
    }
}
