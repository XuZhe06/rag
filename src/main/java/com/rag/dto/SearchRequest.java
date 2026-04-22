package com.rag.dto;

import javax.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class SearchRequest {

    @NotBlank(message = "查询内容不能为空")
    private String query;

    private String kbId;

    private List<String> kbIds;

    private Integer topK = 3;

    private Double minScore = 0.6;
}
