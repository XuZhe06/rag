# 部署指南

## 1. 环境要求

| 组件 | 版本 | 说明 |
|------|------|------|
| JDK | 17+ | Spring Boot 3.2 要求 |
| Maven | 3.8+ | 构建工具 |
| Docker | 20.10+ | 容器化部署 |
| Docker Compose | 2.0+ | 多容器编排 |

---

## 2. Milvus 部署

### 2.1 方式一：Docker Compose (推荐)

创建 `docker-compose.yml`:

```yaml
version: '3.5'

services:
  etcd:
    container_name: milvus-etcd
    image: quay.io/coreos/etcd:v3.5.5
    environment:
      - ETCD_AUTO_COMPACTION_MODE=revision
      - ETCD_AUTO_COMPACTION_RETENTION=1000
      - ETCD_QUOTA_BACKEND_BYTES=4294967296
      - ETCD_SNAPSHOT_COUNT=50000
    volumes:
      - ${DOCKER_VOLUME_DIRECTORY:-.}/volumes/etcd:/etcd
    command: etcd -advertise-client-urls=http://127.0.0.1:2379 -listen-client-urls http://0.0.0.0:2379 --data-dir /etcd

  minio:
    container_name: milvus-minio
    image: minio/minio:RELEASE.2023-03-20T20-16-18Z
    environment:
      MINIO_ROOT_USER: minioadmin
      MINIO_ROOT_PASSWORD: minioadmin
    volumes:
      - ${DOCKER_VOLUME_DIRECTORY:-.}/volumes/minio:/minio_data
    command: minio server /minio_data
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:9000/minio/health/live"]
      interval: 30s
      timeout: 20s
      retries: 3

  milvus-standalone:
    container_name: milvus-standalone
    image: milvusdb/milvus:v2.4.0
    command: ["milvus", "run", "standalone"]
    environment:
      ETCD_ENDPOINTS: etcd:2379
      MINIO_ADDRESS: minio:9000
    volumes:
      - ${DOCKER_VOLUME_DIRECTORY:-.}/volumes/milvus:/var/lib/milvus
    ports:
      - "19530:19530"
      - "9091:9091"
    depends_on:
      - "etcd"
      - "minio"

  attu:
    container_name: milvus-attu
    image: zilliz/attu:v2.4.0
    environment:
      MILVUS_URL: http://milvus-standalone:19530
    ports:
      - "3000:3000"
    depends_on:
      - "milvus-standalone"

networks:
  default:
    name: milvus-network
```

启动 Milvus:

```bash
cd deploy
docker-compose up -d
```

验证服务:

```bash
# 检查容器状态
docker-compose ps

# 查看日志
docker-compose logs -f milvus-standalone

# 测试连接 (需要安装 milvus-cli 或使用 SDK)
```

### 2.2 方式二：Docker 快速启动 (开发环境)

```bash
docker run -d --name milvus-standalone \
  -p 19530:19530 -p 9091:9091 \
  -e ETCD_MODE=standalone \
  -e MINIO_MODE=standalone \
  milvusdb/milvus:v2.4.0 \
  milvus run standalone
```

---

## 3. Embedding 服务部署

### 3.1 本地模型 (bge-large-zh)

使用 Docker 部署文本向量化服务:

```bash
docker run -d --name embedding \
  -p 8000:8000 \
  -v models:/models \
  xorbits/xinference:latest
```

启动后通过 Xinference Web UI 加载 `bge-large-zh-v1.5` 模型。

### 3.2 调用方式

```java
@Service
public class EmbeddingService {
    
    @Value("${embedding.api.url:http://localhost:8000/v1/embeddings}")
    private String embeddingApiUrl;
    
    public List<Float> embed(String text) {
        Map<String, Object> payload = Map.of(
            "model", "bge-large-zh-v1.5",
            "input", text
        );
        
        ResponseEntity<Map> response = restTemplate.postForEntity(
            embeddingApiUrl, 
            payload, 
            Map.class
        );
        
        return extractVector(response.getBody());
    }
}
```

---

## 4. 应用部署

### 4.1 配置文件

创建 `application.yml`:

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/rag_knowledge?useSSL=false&serverTimezone=UTC
    username: rag_user
    password: your_password
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQLDialect

  servlet:
    multipart:
      max-file-size: 100MB
      max-request-size: 100MB

milvus:
  host: localhost
  port: 19530
  database: default

embedding:
  api:
    url: http://localhost:8000/v1/embeddings
    model: bge-large-zh-v1.5
    dimension: 768

rag:
  chunk:
    size: 500
    overlap: 50
  
  async:
    thread-pool:
      core-size: 4
      max-size: 8
      queue-capacity: 100

file:
  upload:
    base-path: ./data/uploads
```

### 4.2 Maven 构建

```bash
# 打包
mvn clean package -DskipTests

# 运行
java -jar target/rag-service-0.0.1-SNAPSHOT.jar

# 或使用 Spring Boot 插件
mvn spring-boot:run
```

### 4.3 Docker 部署

创建 `Dockerfile`:

```dockerfile
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY target/rag-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

构建并运行:

```bash
docker build -t rag-service:latest .
docker run -d --name rag-service \
  -p 8080:8080 \
  -v $(pwd)/data:/app/data \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/rag_knowledge \
  -e MILVUS_HOST=host.docker.internal \
  rag-service:latest
```

---

## 5. 完整启动顺序

```bash
# 1. 启动 MySQL
docker run -d --name mysql \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=rag_knowledge \
  -e MYSQL_USER=rag_user \
  -e MYSQL_PASSWORD=rag_password \
  mysql:8.0

# 2. 启动 Milvus (见上文)
cd deploy && docker-compose up -d

# 3. 启动 Embedding 服务
docker run -d --name embedding -p 8000:8000 xinference

# 4. 等待服务就绪
sleep 30

# 5. 启动应用
mvn spring-boot:run
```

---

## 6. 健康检查

```bash
# 检查应用健康
curl http://localhost:8080/actuator/health

# 检查 Milvus 连接
curl http://localhost:8080/api/v1/health/milvus

# 测试检索接口
curl -X POST http://localhost:8080/api/v1/search \
  -H "Content-Type: application/json" \
  -d '{"kb_id":"test","query":"测试","top_k":1,"min_score":0.5}'
```

---

## 7. 故障排查

### 7.1 Milvus 连接失败

```bash
# 检查 Milvus 状态
docker-compose ps

# 查看端口占用
netstat -tlnp | grep 19530

# 测试连接
telnet localhost 19530
```

### 7.2 向量化失败

```bash
# 检查 Embedding 服务
curl http://localhost:8000/v1/models

# 测试 Embedding API
curl -X POST http://localhost:8000/v1/embeddings \
  -H "Content-Type: application/json" \
  -d '{"model":"bge-large-zh-v1.5","input":"测试"}'
```
