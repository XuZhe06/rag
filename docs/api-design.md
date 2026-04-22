# API 接口设计文档

## 1. API 规范

- 基础路径：`/api/v1`
- 数据格式：JSON (application/json)
- 文件上传：multipart/form-data
- 认证方式：待扩展 (当前无认证)

---

## 2. 知识库管理接口

### 2.1 创建知识库

**请求**
```http
POST /api/v1/knowledge
Content-Type: application/json

{
  "name": "产品知识库",
  "description": "存储产品相关文档和资料",
  "topK": 3,
  "scoreThreshold": 0.6
}
```

**响应**
```json
{
  "status": "success",
  "data": {
    "id": "kb_8f4a9c2e",
    "name": "人力资源知识库",
    "description": "存储公司人力资源相关文档",
    "topK": 3,
    "scoreThreshold": 0.6,
    "createdAt": "2026-04-17T10:30:00"
  }
}
```

---

### 2.2 获取知识库列表

**请求**
```http
GET /api/v1/knowledge
```

**响应**
```json
{
  "status": "success",
  "data": [
    {
      "id": "kb_8f4a9c2e",
      "name": "人力资源知识库",
      "description": "存储公司人力资源相关文档",
      "topK": 3,
      "scoreThreshold": 0.6,
      "documentCount": 15,
      "createdAt": "2026-04-17T10:30:00"
    }
  ]
}
```

---

### 2.3 获取知识库详情

**请求**
```http
GET /api/v1/knowledge/{id}
```

**响应**
```json
{
  "status": "success",
  "data": {
    "id": "kb_8f4a9c2e",
    "name": "人力资源知识库",
    "description": "存储公司人力资源相关文档",
    "topK": 3,
    "scoreThreshold": 0.6,
    "documentCount": 15,
    "documents": [
      {
        "id": "doc_123",
        "fileName": "产品手册.pdf",
        "fileSize": 1024000,
        "status": "COMPLETED",
        "createdAt": "2026-04-17T11:00:00"
      }
    ],
    "createdAt": "2026-04-17T10:30:00"
  }
}
```

---

### 2.4 更新知识库配置

**请求**
```http
PUT /api/v1/knowledge/{id}
Content-Type: application/json

{
  "topK": 5,
  "scoreThreshold": 0.7
}
```

**响应**
```json
{
  "status": "success",
  "data": {
    "id": "kb_8f4a9c2e",
    "name": "人力资源知识库",
    "topK": 5,
    "scoreThreshold": 0.7
  }
}
```

---

### 2.5 删除知识库

**请求**
```http
DELETE /api/v1/knowledge/{id}
```

**响应**
```json
{
  "status": "success",
  "message": "知识库及其相关文档已删除"
}
```

---

## 3. 文档管理接口

### 3.1 上传文档

**请求**
```http
POST /api/v1/document/upload
Content-Type: multipart/form-data

FormData:
  file: <binary>
  kb_id: kb_8f4a9c2e
```

**响应**
```json
{
  "status": "success",
  "data": {
    "id": "doc_a7b3c9d2",
    "fileName": "产品文档.pdf",
    "fileSize": 2048000,
    "kbId": "kb_8f4a9c2e",
    "status": "PROCESSING",
    "message": "文档已接收，正在处理中..."
  }
}
```

---

### 3.2 查询文档处理状态

**请求**
```http
GET /api/v1/document/{id}/status
```

**响应**
```json
{
  "status": "success",
  "data": {
    "id": "doc_a7b3c9d2",
    "fileName": "2024 员工手册.pdf",
    "status": "COMPLETED",
    "progress": 100,
    "chunkCount": 45,
    "errorMessage": null
  }
}
```

---

### 3.3 删除文档

**请求**
```http
DELETE /api/v1/document/{id}
```

**响应**
```json
{
  "status": "success",
  "message": "文档已删除"
}
```

---

## 4. 检索接口

### 4.1 语义检索 (核心接口)

**请求**
```http
POST /api/v1/search
Content-Type: application/json

{
  "kb_id": "kb_8f4a9c2e",
  "query": "产品支持哪些功能？",
  "top_k": 3,
  "min_score": 0.6
}
```

**响应**
```json
{
  "status": "success",
  "data": {
    "query": "产品支持哪些功能？",
    "kbId": "kb_8f4a9c2e",
    "results": [
      {
        "content": "本产品支持多种数据源接入，包括 MySQL、PostgreSQL、MongoDB...",
        "score": 0.89,
        "source_file": "产品文档.pdf",
        "doc_id": "doc_a7b3c9d2",
        "chunk_index": 12
      },
      {
        "content": "系统提供可视化配置界面，用户可通过拖拽方式完成流程设计...",
        "score": 0.75,
        "source_file": "产品文档.pdf",
        "doc_id": "doc_a7b3c9d2",
        "chunk_index": 13
      }
    ],
    "total": 2
  }
}
```

---

### 4.2 跨库检索

**请求**
```http
POST /api/v1/search/cross-kb
Content-Type: application/json

{
  "query": "产品支持哪些功能？",
  "kb_ids": ["kb_8f4a9c2e", "kb_1a2b3c4d"],
  "top_k": 5,
  "min_score": 0.6
}
```

**响应**
```json
{
  "status": "success",
  "data": {
    "query": "产品支持哪些功能？",
    "results": [
      {
        "content": "本产品支持多种数据源接入，包括 MySQL、PostgreSQL、MongoDB...",
        "score": 0.89,
        "kb_id": "kb_8f4a9c2e",
        "kb_name": "产品知识库",
        "source_file": "产品文档.pdf"
      }
    ],
    "total": 1
  }
}
```

---

## 5. 错误响应

### 5.1 通用错误格式
```json
{
  "status": "error",
  "code": "KNOWLEDGE_BASE_NOT_FOUND",
  "message": "知识库不存在",
  "timestamp": "2026-04-17T10:30:00"
}
```

### 5.2 错误码表
| 错误码 | HTTP 状态码 | 说明 |
|--------|-------------|------|
| KNOWLEDGE_BASE_NOT_FOUND | 404 | 知识库不存在 |
| DOCUMENT_NOT_FOUND | 404 | 文档不存在 |
| FILE_PARSE_ERROR | 400 | 文件格式不支持或解析失败 |
| FILE_TOO_LARGE | 400 | 文件超过大小限制 |
| EMBEDDING_SERVICE_ERROR | 503 | Embedding 服务不可用 |
| MILVUS_CONNECTION_ERROR | 503 | 向量数据库连接失败 |

---

## 6. cURL 示例

### 创建知识库
```bash
curl -X POST http://localhost:8080/api/v1/knowledge \
  -H "Content-Type: application/json" \
  -d '{"name":"技术文档","description":"API 文档","topK":3,"scoreThreshold":0.6}'
```

### 上传文档
```bash
curl -X POST http://localhost:8080/api/v1/document/upload \
  -F "file=@product-docs.pdf" \
  -F "kb_id=kb_8f4a9c2e"
```

### 语义检索
```bash
curl -X POST http://localhost:8080/api/v1/search \
  -H "Content-Type: application/json" \
  -d '{"kb_id":"kb_8f4a9c2e","query":"产品功能","top_k":3,"min_score":0.6}'
```
