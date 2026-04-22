# RAG 知识库项目实现状态分析

> 分析日期: 2026-04-19
> 技术栈: Spring Boot 2.7 + MySQL + Milvus + 外部 Embedding API

---

## 一、项目概述

本项目是一个通用的 RAG（检索增强生成）知识库服务，为对话平台提供文档检索能力。系统接收文档（PDF/DOCX/TXT/MD），进行切片和向量化后存入 Milvus，通过语义检索返回相关文本片段。

**核心架构**: Spring Boot REST API → Service 层 → MySQL（元数据）+ Milvus（向量）

---

## 二、已实现功能

### 2.1 知识库管理 (100% 完成)

| 接口 | 状态 | 说明 |
|------|------|------|
| `POST /api/v1/knowledge` | ✅ 完成 | 创建知识库，自动生成 kb_id 和 Milvus collection 映射 |
| `GET /api/v1/knowledge` | ✅ 完成 | 获取知识库列表 |
| `GET /api/v1/knowledge/{id}` | ✅ 完成 | 获取知识库详情（含关联文档列表） |
| `PUT /api/v1/knowledge/{id}` | ✅ 完成 | 更新 topK 和 scoreThreshold 配置 |
| `DELETE /api/v1/knowledge/{id}` | ✅ 完成 | 级联删除知识库、文档、向量数据 |

### 2.2 文档管理 (约 60% 完成)

| 接口 | 状态 | 说明 |
|------|------|------|
| `POST /api/v1/document/upload` | ✅ 完成 | 文件上传、本地存储、元数据记录 |
| `GET /api/v1/document/{id}/status` | ✅ 完成 | 查询文档处理状态 |
| `DELETE /api/v1/document/{id}` | ✅ 完成 | 删除文档、向量、切片记录 |
| 文件类型校验 | ✅ 完成 | 支持 pdf/docx/txt/md/qa |
| 异步处理框架 | ⚠️ 骨架 | 线程池已配置，但实际处理逻辑为空（见"未实现"部分） |

### 2.3 检索服务 (约 30% 完成)

| 接口 | 状态 | 说明 |
|------|------|------|
| `POST /api/v1/search` | ⚠️ 部分完成 | 调用 Milvus 检索，但**未解析结果**到响应体 |
| `POST /api/v1/search/cross-kb` | ❌ 未实现 | 仅有方法骨架，核心逻辑为 TODO |
| Embedding 服务 | ✅ 完成 | RestTemplate 调用外部 Embedding API (bge-large-zh) |

### 2.4 基础设施 (约 80% 完成)

| 组件 | 状态 | 说明 |
|------|------|------|
| Milvus 连接配置 | ✅ 完成 | 支持 milvus.enabled 开关 |
| 异步线程池配置 | ✅ 完成 | documentProcessExecutor，参数可配置 |
| CORS 跨域配置 | ✅ 完成 | /api/** 路径允许跨域 |
| JPA 实体 | ✅ 完成 | KnowledgeBase, Document, DocumentChunk 三个实体 |
| DTO/响应封装 | ✅ 完成 | ApiResponse 统一响应格式 |
| 全局异常处理 | ✅ 完成 | 404/400/500 错误统一处理 |
| 开发/生产环境配置 | ✅ 完成 | application-dev.yml, application-prod.yml |

---

## 三、未实现功能（按优先级排序）

### 🔴 高优先级 — 核心功能缺失

#### 3.1 文档处理流水线（完全未实现）

这是系统最关键的核心流程，当前 `DocumentService.processDocumentAsync()` 方法中全部为 TODO：

```java
// TODO: Implement actual file parsing
// TODO: Implement document splitting
// TODO: Implement embedding and Milvus insert
```

需要实现以下子模块：

| 子模块 | 说明 | 设计参数 |
|--------|------|----------|
| **文件解析器** | 读取 PDF/DOCX/TXT/MD 文件，提取纯文本 | 需要引入 Apache PDFBox, Apache POI 等依赖 |
| **文档切片器** | 按 chunkSize=500、overlap=50 切分文本 | 设计文档已定义，但未编码实现 |
| **向量入库** | 将切片文本转为向量并存入 Milvus | MilvusRepository.insert() 方法缺失 |

**影响**: 没有文档处理流水线，上传的文件永远停留在 PENDING 状态，无法产生可用的向量数据，检索接口必然返回空结果。

#### 3.2 MilvusRepository 缺失方法

| 缺失方法 | 用途 |
|----------|------|
| `insert()` | 插入向量数据到 Milvus（文档处理的核心） |
| `createIndex()` | 创建 IVF_FLAT 向量索引（设计文档要求） |
| Collection 自动创建 | 知识库创建时应自动创建对应 Milvus Collection |

当前 `MilvusRepository` 仅有 `createCollection()`, `hasCollection()`, `search()`, `deleteByDocId()` 四个方法。

#### 3.3 搜索结果解析缺失

`SearchService.search()` 调用了 `milvusRepository.search()` 获取 `SearchResultsWrapper`，但**没有解析结果**：

```java
// 当前代码:
SearchResultsWrapper results = milvusRepository.search(...);
// 直接跳过了 results，response.setTotal(0)

// 应该做的:
// 解析 results 中的 content, score, source_file, doc_id, chunk_index
// 填充到 SearchResponse.results 列表中
// 应用 min_score 过滤
// 设置正确的 total 值
```

### 🟡 中优先级 — 功能不完整

#### 3.4 跨知识库检索（完全未实现）

`SearchService.crossKnowledgeBaseSearch()` 仅有方法骨架：

```java
// TODO: Search across multiple knowledge bases
// Currently iterates each kb and merges results
```

需要实现：遍历多个知识库 → 分别检索 → 合并结果 → 去重排序 → 返回 topK。

#### 3.5 知识库创建时未创建 Milvus Collection

`KnowledgeService.createKnowledgeBase()` 中固定设置 `kb.setMilvusCollection("knowledge_chunks")`，但没有实际调用 `milvusRepository.createCollection()`。所有知识库共用一个 collection（通过 kb_id 过滤），但 collection 本身需要手动创建。

#### 3.6 文档列表接口缺失

API 设计文档中未明确要求，但知识库详情接口需要返回文档列表，缺少独立的 `GET /api/v1/document?kb_id=xxx` 接口来列出某个知识库下的所有文档。

#### 3.7 文档处理进度追踪不真实

`DocumentController.getDocumentStatus()` 中进度是硬编码的：

```java
response.setProgress("COMPLETED".equals(doc.getStatus()) ? 100 : 50);
```

只有 50 和 100 两个值，无法反映真实的处理进度（解析中、切片中、向量化中等阶段）。

### 🟢 低优先级 — 扩展功能

#### 3.8 健康检查端点

部署指南中提到了 `/api/v1/health/milvus` 和 `/actuator/health`，但：
- 项目中没有引入 Spring Boot Actuator 依赖
- 没有健康检查 Controller

#### 3.9 认证/鉴权

API 设计文档标注"认证方式：待扩展 (当前无认证)"，当前所有接口完全开放。

#### 3.10 分页支持

知识库列表接口返回全部结果，未实现分页。

#### 3.11 错误码不完整

API 设计文档定义了 6 个错误码，当前仅实现了 `KNOWLEDGE_BASE_NOT_FOUND`，缺失：
- `DOCUMENT_NOT_FOUND`
- `FILE_PARSE_ERROR`
- `FILE_TOO_LARGE`
- `EMBEDDING_SERVICE_ERROR`
- `MILVUS_CONNECTION_ERROR`

---

## 四、实现状态总结

| 模块 | 完成度 | 说明 |
|------|--------|------|
| 知识库 CRUD | 100% | 全部接口可用 |
| 文档上传/删除 | 80% | 接口完成，但异步处理为空 |
| 文档处理流水线 | 0% | **核心缺失**：解析、切片、向量化均未实现 |
| 单知识库检索 | 30% | 框架完成，结果解析缺失 |
| 跨知识库检索 | 10% | 仅有方法骨架 |
| Embedding 服务 | 90% | API 调用完成，缺重试/降级 |
| Milvus 封装 | 50% | 缺 insert、索引创建 |
| 异常处理 | 60% | 基础完成，缺部分错误码 |
| 基础设施 | 80% | 配置齐全，缺 Actuator |

---

## 五、建议实施顺序

1. **实现 MilvusRepository.insert()** — 向量入库的基础
2. **实现文件解析器** — PDF/DOCX/TXT/MD 文本提取
3. **实现文档切片器** — 按 500/50 参数切分
4. **串联文档处理流水线** — 解析 → 切片 → 向量化 → 入库
5. **实现搜索结果解析** — 将 SearchResultsWrapper 转为 SearchResponse
6. **实现跨知识库检索** — 多库查询 + 合并排序
7. **知识库创建时自动创建 Milvus Collection**
8. **补充错误码和健康检查端点**
