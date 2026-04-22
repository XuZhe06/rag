# 数据库设计文档

## 1. Milvus 向量数据库

### 1.1 Collection: knowledge_chunks

存储文档切片的向量和元数据。

#### 字段定义

| 字段名 | 类型 | 长度 | 说明 | 索引 |
|--------|------|------|------|------|
| id | INT64 | - | 主键，自增 ID | PRIMARY |
| vector | FLOAT_VECTOR | 768 | 文本向量 | IVF_FLAT |
| kb_id | VARCHAR | 64 | 知识库 ID | INVERTED |
| doc_id | VARCHAR | 64 | 文档 ID | - |
| content | VARCHAR | 65535 | 切片原文 | - |
| source_file | VARCHAR | 256 | 源文件名 | - |
| chunk_index | INT64 | - | 切片在文档中的序号 | - |
| created_at | INT64 | - | 创建时间戳 | - |

#### Schema 建表语句 (Java SDK)

```java
// 创建 Collection
CreateCollectionParam.Builder.newBuilder()
    .withCollectionName("knowledge_chunks")
    .withSchema(
        FieldType.newBuilder().withName("id").withDataType(DataType.Int64).withPrimaryKey(true).withAutoID(true).build(),
        FieldType.newBuilder().withName("vector").withDataType(DataType.FloatVector).withDimension(768).build(),
        FieldType.newBuilder().withName("kb_id").withDataType(DataType.VarChar).withMaxLength(64).build(),
        FieldType.newBuilder().withName("doc_id").withDataType(DataType.VarChar).withMaxLength(64).build(),
        FieldType.newBuilder().withName("content").withDataType(DataType.VarChar).withMaxLength(65535).build(),
        FieldType.newBuilder().withName("source_file").withDataType(DataType.VarChar).withMaxLength(256).build(),
        FieldType.newBuilder().withName("chunk_index").withDataType(DataType.Int64).build(),
        FieldType.newBuilder().withName("created_at").withDataType(DataType.Int64).build()
    ).build();

// 创建向量索引
CreateIndexParam.Builder.newBuilder()
    .withCollectionName("knowledge_chunks")
    .withFieldName("vector")
    .withIndexType(IndexType.IVF_FLAT)
    .withMetricType(MetricType.COSINE)
    .withExtraParam("{\"nlist\":1024}")
    .build();

// 创建标量索引 (用于过滤)
CreateIndexParam.Builder.newBuilder()
    .withCollectionName("knowledge_chunks")
    .withFieldName("kb_id")
    .withIndexType(IndexType.INVERTED)
    .build();
```

#### 检索示例

```java
// 带过滤的 ANN 检索
SearchParam searchParam = SearchParam.newBuilder()
    .withCollectionName("knowledge_chunks")
    .withVectors(Collections.singletonList(queryVector))
    .withVectorFieldName("vector")
    .withMetricType(MetricType.COSINE)
    .withTopK(topK)
    .withExpr("kb_id == 'kb_8f4a9c2e' && score >= 0.6")
    .withOutFields(Arrays.asList("content", "source_file", "chunk_index"))
    .build();
```

---

## 2. MySQL 关系型数据库

### 2.1 表：knowledge_base (知识库元数据)

| 列名 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | VARCHAR(64) | PRIMARY KEY | 知识库 ID (kb_xxx) |
| name | VARCHAR(256) | NOT NULL | 知识库名称 |
| description | VARCHAR(1024) | NULL | 描述 |
| top_k | INT | DEFAULT 3 | 默认召回数量 |
| score_threshold | DECIMAL(5,4) | DEFAULT 0.6000 | 默认相似度阈值 |
| milvus_collection | VARCHAR(128) | NOT NULL | 对应的 Milvus Collection 名 |
| document_count | INT | DEFAULT 0 | 文档数量 (冗余) |
| chunk_count | INT | DEFAULT 0 | 切片数量 (冗余) |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| updated_at | TIMESTAMP | ON UPDATE CURRENT_TIMESTAMP | 更新时间 |

```sql
CREATE TABLE knowledge_base (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(256) NOT NULL,
    description VARCHAR(1024),
    top_k INT DEFAULT 3,
    score_threshold DECIMAL(5,4) DEFAULT 0.6000,
    milvus_collection VARCHAR(128) NOT NULL,
    document_count INT DEFAULT 0,
    chunk_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

### 2.2 表：document (文档元数据)

| 列名 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | VARCHAR(64) | PRIMARY KEY | 文档 ID (doc_xxx) |
| kb_id | VARCHAR(64) | NOT NULL, INDEX | 所属知识库 ID |
| file_name | VARCHAR(256) | NOT NULL | 原始文件名 |
| file_path | VARCHAR(512) | NOT NULL | 本地存储路径 |
| file_size | BIGINT | NOT NULL | 文件大小 (字节) |
| file_type | VARCHAR(32) | NOT NULL | 文件类型 (pdf/docx/txt/md) |
| status | VARCHAR(32) | NOT NULL | PENDING/PROCESSING/COMPLETED/FAILED |
| error_message | TEXT | NULL | 错误信息 |
| chunk_count | INT | DEFAULT 0 | 切片数量 |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| updated_at | TIMESTAMP | ON UPDATE CURRENT_TIMESTAMP | 更新时间 |

```sql
CREATE TABLE document (
    id VARCHAR(64) PRIMARY KEY,
    kb_id VARCHAR(64) NOT NULL,
    file_name VARCHAR(256) NOT NULL,
    file_path VARCHAR(512) NOT NULL,
    file_size BIGINT NOT NULL,
    file_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    error_message TEXT,
    chunk_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_kb_id (kb_id),
    INDEX idx_status (status),
    INDEX idx_kb_status (kb_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

### 2.3 表：document_chunk (文档切片记录)

可选表，用于记录切片明细，方便追溯。

| 列名 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PRIMARY KEY, AUTO_INCREMENT | 自增 ID |
| doc_id | VARCHAR(64) | NOT NULL, INDEX | 所属文档 ID |
| kb_id | VARCHAR(64) | NOT NULL, INDEX | 所属知识库 ID |
| milvus_id | BIGINT | NOT NULL | Milvus 中的 ID |
| content | TEXT | NOT NULL | 切片内容 |
| chunk_index | INT | NOT NULL | 切片序号 |
| embedding_dimension | INT | DEFAULT 768 | 向量维度 |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP | 创建时间 |

```sql
CREATE TABLE document_chunk (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doc_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    milvus_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    chunk_index INT NOT NULL,
    embedding_dimension INT DEFAULT 768,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_doc_id (doc_id),
    INDEX idx_kb_id (kb_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

## 3. 实体关系图

```
┌─────────────────────┐
│  knowledge_base     │
│─────────────────────│
│ PK id               │
│    name             │
│    description      │
│    top_k            │
│    score_threshold  │
└─────────┬───────────┘
          │ 1
          │
          │ n
┌─────────▼───────────┐
│     document        │
│─────────────────────│
│ PK id               │
│ FK kb_id            │
│    file_name        │
│    file_path        │
│    status           │
│    chunk_count      │
└─────────┬───────────┘
          │ 1
          │
          │ n
┌─────────▼───────────┐
│   document_chunk    │
│─────────────────────│
│ PK id               │
│ FK doc_id           │
│ FK kb_id            │
│    milvus_id        │───────► Milvus (knowledge_chunks)
│    content          │
│    chunk_index      │
└─────────────────────┘
```

---

## 4. 数据字典

### 4.1 document.status

| 值 | 说明 |
|----|------|
| PENDING | 已接收，等待处理 |
| PROCESSING | 正在处理中 |
| COMPLETED | 处理完成，已向量化入库 |
| FAILED | 处理失败 |

### 4.2 file_type

| 值 | 说明 |
|----|------|
| pdf | PDF 文档 |
| docx | Word 文档 |
| txt | 纯文本 |
| md | Markdown |
| qa | QA 问答对 |
