package com.rag.dto;

import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class KnowledgeBaseRequest {

    @NotBlank(message = "知识库名称不能为空")
    private String name;

    private String description;

    private Integer topK = 3;

    private Double scoreThreshold = 0.6;
}
