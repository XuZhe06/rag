package com.rag.dto;

import lombok.Data;

import java.util.List;

@Data
public class SearchResponse {
    private String query;
    private String kbId;
    private List<SearchResult> results;
    private Integer total;

    @Data
    public static class SearchResult {
        private String content;
        private Double score;
        private String sourceFile;
        private String docId;
        private Integer chunkIndex;
        private String kbId;
        private String kbName;
    }
}
