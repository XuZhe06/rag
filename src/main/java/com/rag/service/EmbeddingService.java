package com.rag.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    @Value("${embedding.api.url:http://localhost:8000/v1/embeddings}")
    private String embeddingApiUrl;

    @Value("${embedding.api.model:bge-large-zh-v1.5}")
    private String model;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 将文本转换为向量
     */
    public List<Float> embed(String text) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("model", model);
            payload.put("input", text);

            JsonNode response = restTemplate.postForObject(
                    embeddingApiUrl, payload, JsonNode.class);

            return extractVector(response);
        } catch (RestClientException e) {
            log.error("Embedding API call failed", e);
            throw new RuntimeException("向量化服务不可用", e);
        }
    }

    private List<Float> extractVector(JsonNode response) {
        if (response == null || !response.has("data")) {
            throw new RuntimeException("向量化服务返回空结果");
        }
        JsonNode embedding = response.get("data").get(0).get("embedding");
        List<Float> vector = new ArrayList<>();
        for (JsonNode node : embedding) {
            vector.add(node.floatValue());
        }
        return vector;
    }
}
