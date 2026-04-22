# 架构设计文档

## 1. 系统架构

```
┌─────────────────────────────────────────────────────────────┐
│                      客户端层                                │
│         (Web 控制台 / 对话平台 / 第三方系统)                    │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼ HTTP/REST
┌─────────────────────────────────────────────────────────────┐
│                     API 网关层                                │
│              (Spring Boot Controller)                       │
│         /api/v1/knowledge, /document, /search               │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                     服务层                                   │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │KnowledgeSvc │  │DocumentSvc  │  │EmbeddingSvc │         │
│  └─────────────┘  └─────────────┘  └─────────────┘         │
│         │                │                │                 │
│         ▼                ▼                ▼                 │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │  KB 管理     │  │ 文档解析     │  │ 向量化       │         │
│  │  配置管理     │  │ 切片处理     │  │ 相似度计算   │         │
│  └─────────────┘  └─────────────┘  └─────────────┘         │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                     数据访问层                                │
│  ┌─────────────────┐                    ┌─────────────────┐ │
│  │ MilvusRepository│                    │ KBRepository    │ │
│  │ (向量数据存储)   │                    │ (MySQL 元数据)   │ │
│  └─────────────────┘                    └─────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                            │
            ┌───────────────┴───────────────┐
            ▼                               ▼
┌───────────────────────┐       ┌───────────────────────┐
│      Milvus           │       │     MySQL/H2          │
│   (向量数据库)         │       │   (关系型数据库)       │
│  - 向量数据            │       │  - 知识库元数据        │
│  - 相似度索引          │       │  - 文档元数据          │
│  - 元数据过滤          │       │  - 配置信息           │
└───────────────────────┘       └───────────────────────┘
```

## 2. 模块划分

### 2.1 Controller 层
| 类名 | 路径 | 职责 |
|------|------|------|
| KnowledgeController | `/api/v1/knowledge` | 知识库 CRUD |
| DocumentController | `/api/v1/document` | 文档上传、删除 |
| SearchController | `/api/v1/search` | 语义检索 |

### 2.2 Service 层
| 类名 | 职责 |
|------|------|
| KnowledgeService | 知识库创建/删除/配置管理 |
| DocumentService | 文档解析、切片、异步向量化 |
| EmbeddingService | 调用 Embedding 模型、向量计算 |
| SearchService | 检索、过滤、排序 |

## 7. 定位说明

本系统是一个**通用的知识库服务**，为对话平台提供 RAG（检索增强生成）能力。

- **输入**：各类文档（产品文档、技术手册、业务资料等）
- **输出**：与用户问题相关的文本片段
- **集成方式**：对话平台调用本系统的检索接口，获取相关片段后送入 LLM 生成回答
- **解耦设计**：本系统不直接调用 LLM，仅负责检索

### 2.3 Repository 层
| 类名 | 职责 |
|------|------|
| MilvusRepository | Milvus 集合管理、向量 CRUD |
| KnowledgeBaseRepository | 知识库元数据 (JPA) |
| DocumentRepository | 文档元数据 (JPA) |

### 2.4 Config 层
| 类名 | 职责 |
|------|------|
| MilvusConfig | Milvus 连接配置 |
| AsyncConfig | 线程池配置 |
| WebConfig | CORS、文件上传配置 |

## 3. 数据流

### 3.1 文档上传流程
```
1. POST /api/v1/document/upload (file, kb_id)
2. Controller → DocumentService.upload()
3. 保存文件到本地存储
4. 记录文档元数据到 MySQL (status=PENDING)
5. 异步执行 @Async:
   a. FileParser.parse() → 提取文本
   b. DocumentSplitter.split() → 切片 (500 字+50 重叠)
   c. EmbeddingService.embed() → 调用模型 API
   d. MilvusRepository.insert() → 存入向量
   e. 更新文档状态 (status=COMPLETED)
6. 返回上传结果
```

### 3.2 检索流程
```
1. POST /api/v1/search {kb_id, query, top_k, min_score}
2. SearchController → SearchService.search()
3. EmbeddingService.embedQuery(query) → 查询向量
4. MilvusRepository.search(vector, kb_id, top_k) → ANN 检索
5. 过滤 score < min_score 的结果
6. 返回排序后的文档片段
```

## 4. 核心类设计

### 4.1 KnowledgeBase (实体类)
```java
@Entity
@Table(name = "knowledge_base")
public class KnowledgeBase {
    @Id
    private String id;              // UUID
    private String name;            // 知识库名称
    private String description;     // 描述
    private Integer topK;           // 默认召回数量
    private Double scoreThreshold;  // 默认相似度阈值
    private LocalDateTime createdAt;
}
```

### 4.2 Document (实体类)
```java
@Entity
@Table(name = "document")
public class Document {
    @Id
    private String id;
    private String kbId;            // 所属知识库
    private String fileName;
    private String filePath;
    private Long fileSize;
    private String status;          // PENDING/PROCESSING/COMPLETED/FAILED
    private String errorMessage;
    private LocalDateTime createdAt;
}
```

### 4.3 DocumentService (核心服务)
```java
@Service
public class DocumentService {
    
    @Autowired private MilvusRepository milvusRepo;
    @Autowired private EmbeddingService embeddingService;
    @Autowired private DocumentSplitter splitter;
    
    @Transactional
    public Document upload(MultipartFile file, String kbId);
    
    @Async
    public void processDocument(Document doc);
    
    private List<String> parseFile(MultipartFile file);
    private List<DocumentChunk> splitChunks(String content, String docId);
    private List<Float> embed(String text);
}
```

## 5. 切片策略

```
原文：[0..........................................................5000 字符]
           │←500→│
切片 1:    [██████████]
              │←50→│
切片 2:          [██████████]
                    │←50→│
切片 3:                [██████████]

参数:
- chunkSize: 500 字符
- overlap: 50 字符
```

## 6. Milvus 集合设计

```
Collection: knowledge_chunks
Fields:
  - id: INT64 (主键)
  - vector: FLOAT_VECTOR(768)  // Embedding 维度
  - kb_id: VARCHAR(64)         // 知识库 ID (标量索引)
  - doc_id: VARCHAR(64)        // 文档 ID
  - content: VARCHAR(65535)    // 切片内容
  - source_file: VARCHAR(256)  // 源文件名
  - chunk_index: INT64         // 切片序号

Index:
  - vector: IVF_FLAT, nlist=1024
  - kb_id: inverted index
```
