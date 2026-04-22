package com.rag.controller;

import com.rag.dto.*;
import com.rag.service.SearchService;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @PostMapping
    public ApiResponse<SearchResponse> search(@Valid @RequestBody SearchRequest request) {
        SearchResponse response = searchService.search(request);
        return ApiResponse.success(response);
    }

    @PostMapping("/cross-kb")
    public ApiResponse<SearchResponse> crossKnowledgeBaseSearch(
            @Valid @RequestBody SearchRequest request) {
        SearchResponse response = searchService.crossKnowledgeBaseSearch(request);
        return ApiResponse.success(response);
    }
}
