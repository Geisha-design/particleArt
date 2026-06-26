package com.lotus.particlesearch.modules.document.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lotus.particlesearch.common.exception.BizException;
import com.lotus.particlesearch.common.result.PageResult;
import com.lotus.particlesearch.common.result.ResultCode;
import com.lotus.particlesearch.modules.document.dto.DocumentSearchRequest;
import com.lotus.particlesearch.modules.document.dto.DocumentVO;
import com.lotus.particlesearch.modules.document.entity.Document;
import com.lotus.particlesearch.modules.document.mapper.DocumentMapper;
import com.lotus.particlesearch.modules.oss.service.OssService;
import com.lotus.particlesearch.util.FullTextQueryHelper;
import com.lotus.particlesearch.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentMapper documentMapper;
    private final OssService ossService;
    private final Tika tika = new Tika();

    /** 正文最大提取长度，避免超长文档撑爆 TEXT 字段 */
    private static final int MAX_CONTENT_LEN = 60000;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long upload(MultipartFile file, String title, String tags, Long categoryId) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.FILE_UPLOAD_ERROR);
        }
        String originalName = file.getOriginalFilename();
        String fileType = StringUtils.getFilenameExtension(originalName);

        // 1) 上传至 OSS
        String objectKey = ossService.upload(file, "doc");

        // 2) 用 Tika 提取正文（失败不影响入库，仅正文为空）
        String content = extractContent(file);

        // 3) 落库（content 字段触发 FULLTEXT 索引）
        Document doc = new Document();
        doc.setTitle(StringUtils.hasText(title) ? title : originalName);
        doc.setFileName(originalName);
        doc.setObjectKey(objectKey);
        doc.setFileType(fileType != null ? fileType.toLowerCase() : null);
        doc.setFileSize(file.getSize());
        doc.setTags(tags);
        doc.setCategoryId(categoryId);
        doc.setContent(content);
        doc.setSummary(buildSummary(content));
        doc.setOwnerId(SecurityUtils.getCurrentUserId());
        documentMapper.insert(doc);
        return doc.getId();
    }

    @Override
    public PageResult<DocumentVO> search(DocumentSearchRequest request) {
        IPage<DocumentVO> page = new Page<>(request.getCurrent(), request.getSize());
        // 将用户关键词转为 MySQL 布尔模式安全语法
        String booleanKeyword = FullTextQueryHelper.toBooleanMode(request.getKeyword());
        IPage<DocumentVO> result = documentMapper.searchByFullText(
                page, booleanKeyword, request.getFileType(), request.getCategoryId());
        return PageResult.of(result);
    }

    @Override
    public String getDownloadUrl(Long id) {
        Document doc = documentMapper.selectById(id);
        if (doc == null) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        return ossService.generatePresignedUrl(doc.getObjectKey());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Document doc = documentMapper.selectById(id);
        if (doc == null) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        documentMapper.deleteById(id);   // 逻辑删除
        try {
            ossService.delete(doc.getObjectKey());
        } catch (Exception e) {
            log.warn("OSS 对象删除失败，objectKey={}", doc.getObjectKey(), e);
        }
    }

    private String extractContent(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            String text = tika.parseToString(in);
            if (text != null && text.length() > MAX_CONTENT_LEN) {
                text = text.substring(0, MAX_CONTENT_LEN);
            }
            return text;
        } catch (Exception e) {
            log.warn("文档正文提取失败: {}", file.getOriginalFilename(), e);
            return null;
        }
    }

    private String buildSummary(String content) {
        if (!StringUtils.hasText(content)) {
            return null;
        }
        String trimmed = content.replaceAll("\\s+", " ").trim();
        return trimmed.length() > 200 ? trimmed.substring(0, 200) : trimmed;
    }
}
