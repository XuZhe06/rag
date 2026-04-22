package com.rag.controller;

import com.rag.dto.ApiResponse;
import com.rag.dto.DocumentResponse;
import com.rag.entity.Document;
import com.rag.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/document")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping("/upload")
    public ApiResponse<DocumentResponse> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("kb_id") String kbId) {
        Document doc = documentService.uploadDocument(file, kbId);
        DocumentResponse response = toResponse(doc);
        return ApiResponse.success(response);
    }

    @GetMapping("/{id}/status")
    public ApiResponse<DocumentResponse> getDocumentStatus(@PathVariable String id) {
        Document doc = documentService.getDocument(id);
        DocumentResponse response = toResponse(doc);
        response.setProgress("COMPLETED".equals(doc.getStatus()) ? 100 : 50);
        return ApiResponse.success(response);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteDocument(@PathVariable String id) {
        documentService.deleteDocument(id);
        return ApiResponse.success(null, "文档已删除");
    }

    private DocumentResponse toResponse(Document doc) {
        DocumentResponse response = new DocumentResponse();
        response.setId(doc.getId());
        response.setFileName(doc.getFileName());
        response.setFileSize(doc.getFileSize());
        response.setKbId(doc.getKbId());
        response.setStatus(doc.getStatus());
        response.setChunkCount(doc.getChunkCount());
        response.setErrorMessage(doc.getErrorMessage());
        response.setCreatedAt(doc.getCreatedAt());
        return response;
    }
}
