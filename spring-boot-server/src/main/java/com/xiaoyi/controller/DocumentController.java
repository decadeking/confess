package com.xiaoyi.controller;

import com.xiaoyi.dto.ApiResponse;
import com.xiaoyi.entity.Document;
import com.xiaoyi.service.DocumentService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @GetMapping
    public ApiResponse<List<Document>> list(HttpServletRequest request,
                                             @RequestParam(required = false) String category) {
        Long userId = getUserId(request);
        List<Document> docs = (category == null || category.isBlank())
                ? documentService.listByUser(userId)
                : documentService.listByCategory(userId, category);
        return ApiResponse.success(docs);
    }

    @GetMapping("/categories")
    public ApiResponse<List<String>> categories(HttpServletRequest request) {
        return ApiResponse.success(documentService.categories(getUserId(request)));
    }

    @PostMapping
    public ApiResponse<Document> create(HttpServletRequest request,
                                         @RequestBody Map<String, String> body) {
        Document doc = documentService.create(
                getUserId(request),
                body.get("title"),
                body.get("content"),
                body.get("category"),
                body.get("tags"));
        return ApiResponse.success(doc);
    }

    @PutMapping("/{id}")
    public ApiResponse<Document> update(HttpServletRequest request,
                                         @PathVariable Long id,
                                         @RequestBody Map<String, String> body) {
        Document doc = documentService.update(
                getUserId(request), id,
                body.get("title"), body.get("content"),
                body.get("category"), body.get("tags"));
        return ApiResponse.success(doc);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(HttpServletRequest request, @PathVariable Long id) {
        documentService.delete(getUserId(request), id);
        return ApiResponse.success(null);
    }

    /** FastAPI 向量化完成后的回调接口（内部调用）。
     *  body: { "status": 1, "chunk_count": 12 }
     *  status: 1=成功 2=失败
     */
    @PostMapping("/{id}/vectorized")
    public ApiResponse<Map<String, Object>> markVectorized(@PathVariable Long id,
                                                            @RequestBody Map<String, Object> body) {
        Integer status = (Integer) body.get("status");
        Integer chunkCount = body.get("chunk_count") instanceof Number n
                ? n.intValue() : 0;
        boolean ok = documentService.markVectorized(id, status, chunkCount);
        return ApiResponse.success(Map.of(
                "doc_id", id,
                "updated", ok,
                "status", status == null ? 0 : status,
                "chunk_count", chunkCount));
    }
}
