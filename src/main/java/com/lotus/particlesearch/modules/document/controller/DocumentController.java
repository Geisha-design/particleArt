package com.lotus.particlesearch.modules.document.controller;

import com.lotus.particlesearch.common.result.PageResult;
import com.lotus.particlesearch.common.result.R;
import com.lotus.particlesearch.modules.document.dto.DocumentSearchRequest;
import com.lotus.particlesearch.modules.document.dto.DocumentVO;
import com.lotus.particlesearch.modules.document.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "文档管理", description = "文档上传 / 全文搜索 / 下载 / 删除")
@RestController
@RequestMapping("/doc")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @Operation(summary = "上传文档")
    @PreAuthorize("hasAuthority('doc:upload')")
    @PostMapping("/upload")
    public R<Long> upload(@RequestParam("file") MultipartFile file,
                          @Parameter(description = "标题") @RequestParam(required = false) String title,
                          @Parameter(description = "标签,逗号分隔") @RequestParam(required = false) String tags,
                          @Parameter(description = "分类ID") @RequestParam(required = false) Long categoryId) {
        return R.success(documentService.upload(file, title, tags, categoryId));
    }

    @Operation(summary = "全文搜索文档")
    @PreAuthorize("hasAuthority('doc:search')")
    @PostMapping("/search")
    public R<PageResult<DocumentVO>> search(@Valid @RequestBody DocumentSearchRequest request) {
        return R.success(documentService.search(request));
    }

    @Operation(summary = "获取文档临时下载地址")
    @PreAuthorize("hasAuthority('doc:download')")
    @GetMapping("/{id}/download-url")
    public R<String> downloadUrl(@PathVariable Long id) {
        return R.success(documentService.getDownloadUrl(id));
    }

    @Operation(summary = "删除文档")
    @PreAuthorize("hasAuthority('doc:delete')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return R.success();
    }
}
