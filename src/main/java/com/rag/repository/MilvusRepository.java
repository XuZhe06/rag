package com.rag.repository;

import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.DataType;
import io.milvus.grpc.MutationResult;
import io.milvus.grpc.SearchResults;
import io.milvus.param.R;
import io.milvus.param.RpcStatus;
import io.milvus.param.collection.*;
import io.milvus.param.dml.DeleteParam;
import io.milvus.param.dml.SearchParam;
import io.milvus.response.SearchResultsWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Milvus 向量数据操作封装
 */
@Slf4j
@Repository
@ConditionalOnBean(MilvusServiceClient.class)
@RequiredArgsConstructor
public class MilvusRepository {

    private final MilvusServiceClient milvusClient;

    public void createCollection(String collectionName) {
        // Build schema
        List<FieldType> fields = new ArrayList<>();
        fields.add(FieldType.newBuilder().withName("id").withDataType(DataType.Int64)
                .withPrimaryKey(true).withAutoID(true).build());
        fields.add(FieldType.newBuilder().withName("vector").withDataType(DataType.FloatVector)
                .withDimension(768).build());
        fields.add(FieldType.newBuilder().withName("kb_id").withDataType(DataType.VarChar)
                .withMaxLength(64).build());
        fields.add(FieldType.newBuilder().withName("doc_id").withDataType(DataType.VarChar)
                .withMaxLength(64).build());
        fields.add(FieldType.newBuilder().withName("content").withDataType(DataType.VarChar)
                .withMaxLength(65535).build());
        fields.add(FieldType.newBuilder().withName("source_file").withDataType(DataType.VarChar)
                .withMaxLength(256).build());
        fields.add(FieldType.newBuilder().withName("chunk_index").withDataType(DataType.Int64).build());
        fields.add(FieldType.newBuilder().withName("created_at").withDataType(DataType.Int64).build());

        CreateCollectionParam.Builder builder = CreateCollectionParam.newBuilder()
                .withCollectionName(collectionName)
                .withShardsNum(1);
        for (FieldType f : fields) {
            builder.addFieldType(f);
        }

        R<RpcStatus> response = milvusClient.createCollection(builder.build());
        if (response.getStatus() != 0) {
            log.error("Failed to create collection: {}", response.getMessage());
            throw new RuntimeException("Failed to create collection: " + response.getMessage());
        }
        log.info("Collection created: {}", collectionName);
    }

    public boolean hasCollection(String collectionName) {
        R<Boolean> response = milvusClient.hasCollection(
                HasCollectionParam.newBuilder().withCollectionName(collectionName).build());
        return response.getStatus() == 0 && Boolean.TRUE.equals(response.getData());
    }

    public SearchResultsWrapper search(String collectionName,
                                        List<Float> vector,
                                        String kbId,
                                        int topK) {
        SearchParam.Builder searchBuilder = SearchParam.newBuilder()
                .withCollectionName(collectionName)
                .withVectors(Collections.singletonList(vector))
                .withVectorFieldName("vector")
                .withTopK(topK)
                .withOutFields(new ArrayList<String>() {{
                    add("content"); add("source_file"); add("doc_id"); add("chunk_index"); add("kb_id");
                }});

        if (kbId != null && !kbId.isEmpty()) {
            searchBuilder.withExpr("kb_id == \"" + kbId + "\"");
        }

        SearchParam searchParam = searchBuilder.build();
        R<SearchResults> response = milvusClient.search(searchParam);
        if (response.getStatus() != 0) {
            log.error("Milvus search failed: {}", response.getMessage());
            throw new RuntimeException("Milvus search failed: " + response.getMessage());
        }
        return new SearchResultsWrapper(response.getData().getResults());
    }

    public void deleteByDocId(String collectionName, String docId) {
        R<MutationResult> response = milvusClient.delete(
                DeleteParam.newBuilder()
                        .withCollectionName(collectionName)
                        .withExpr("doc_id == \"" + docId + "\"")
                        .build());
        if (response.getStatus() != 0) {
            log.error("Failed to delete vectors for doc {}: {}", docId, response.getMessage());
        }
    }
}
