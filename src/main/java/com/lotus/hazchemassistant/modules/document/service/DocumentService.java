package com.lotus.hazchemassistant.modules.document.service;

import com.lotus.hazchemassistant.common.result.PageResult;
import com.lotus.hazchemassistant.modules.document.dto.DocumentSearchRequest;
import com.lotus.hazchemassistant.modules.document.dto.DocumentVO;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentService {

    /** 上传文档：存 OSS + 提取正文 + 落库（建立全文索引） */
    Long upload(MultipartFile file, String title, String tags, Long categoryId);

    /** 全文检索 */
    PageResult<DocumentVO> search(DocumentSearchRequest request);

    /** 获取文档的临时下载地址（预签名 URL） */
    String getDownloadUrl(Long id);

    /** 删除文档（逻辑删除 + 删除 OSS 对象） */
    void delete(Long id);
}
