package com.rag.service;

import com.rag.entity.Document;
import com.rag.entity.KnowledgeBase;
import com.rag.repository.DocumentRepository;
import com.rag.repository.DocumentChunkRepository;
import com.rag.repository.KnowledgeBaseRepository;
import com.rag.repository.MilvusRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Slf4j
@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingService embeddingService;

    @Autowired(required = false)
    private MilvusRepository milvusRepository;

    @Autowired
    public DocumentService(DocumentRepository documentRepository,
                           KnowledgeBaseRepository knowledgeBaseRepository,
                           DocumentChunkRepository chunkRepository,
                           EmbeddingService embeddingService) {
        this.documentRepository = documentRepository;
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.chunkRepository = chunkRepository;
        this.embeddingService = embeddingService;
    }

    @Value("${file.upload.base-path:./data/uploads}")
    private String uploadBasePath;

    @Transactional
    public Document uploadDocument(MultipartFile file, String kbId) {
        // Validate knowledge base exists
        KnowledgeBase kb = knowledgeBaseRepository.findById(kbId)
                .orElseThrow(() -> new IllegalArgumentException("知识库不存在: " + kbId));

        // Validate file type
        String fileName = file.getOriginalFilename();
        String fileType = getFileType(fileName);

        // Save file
        String storagePath = saveFile(file, kbId);

        // Create document record
        Document doc = new Document();
        doc.setId("doc_" + UUID.randomUUID().toString().substring(0, 8));
        doc.setKbId(kbId);
        doc.setFileName(fileName);
        doc.setFilePath(storagePath);
        doc.setFileSize(file.getSize());
        doc.setFileType(fileType);
        doc.setStatus("PENDING");
        doc.setChunkCount(0);

        documentRepository.save(doc);

        // Async process document
        processDocumentAsync(doc);

        log.info("Document uploaded: {} for kb: {}", doc.getId(), kbId);
        return doc;
    }

    public Document getDocument(String id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("文档不存在: " + id));
    }

    @Transactional
    public void deleteDocument(String id) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("文档不存在: " + id));

        // Delete vectors from Milvus
        KnowledgeBase kb = knowledgeBaseRepository.findById(doc.getKbId())
                .orElseThrow(() -> new IllegalArgumentException("知识库不存在: " + doc.getKbId()));
        if (milvusRepository != null) {
            milvusRepository.deleteByDocId(kb.getMilvusCollection(), doc.getId());
        }

        // Delete chunk records
        chunkRepository.deleteByDocId(id);

        // Delete file
        try {
            Files.deleteIfExists(Paths.get(doc.getFilePath()));
        } catch (IOException e) {
            log.warn("Failed to delete file: {}", doc.getFilePath(), e);
        }

        documentRepository.delete(doc);
        log.info("Document deleted: {}", id);
    }

    @Async("documentProcessExecutor")
    public void processDocumentAsync(Document doc) {
        try {
            doc.setStatus("PROCESSING");
            documentRepository.save(doc);

            // TODO: Implement actual file parsing
            // String content = fileParser.parse(doc.getFilePath());

            // TODO: Implement document splitting
            // List<String> chunks = documentSplitter.split(content);

            // TODO: Implement embedding and Milvus insert
            // for (String chunk : chunks) {
            //     List<Float> vector = embeddingService.embed(chunk);
            //     milvusRepository.insert(vector, doc.getKbId(), doc.getId(), chunk, ...);
            // }

            doc.setStatus("COMPLETED");
            doc.setChunkCount(0);
            documentRepository.save(doc);

            log.info("Document processed: {}", doc.getId());
        } catch (Exception e) {
            doc.setStatus("FAILED");
            doc.setErrorMessage(e.getMessage());
            documentRepository.save(doc);
            log.error("Document processing failed: {}", doc.getId(), e);
        }
    }

    private String getFileType(String fileName) {
        if (fileName == null) return "unknown";
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        switch (ext) {
            case "pdf": return "pdf";
            case "docx": return "docx";
            case "txt": return "txt";
            case "md": return "md";
            case "qa": return "qa";
            default: return "unknown";
        }
    }

    private String saveFile(MultipartFile file, String kbId) {
        try {
            Path uploadPath = Paths.get(uploadBasePath, kbId);
            Files.createDirectories(uploadPath);

            String uniqueName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path targetPath = uploadPath.resolve(uniqueName);
            file.transferTo(targetPath.toFile());

            return targetPath.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new RuntimeException("文件保存失败", e);
        }
    }
}
