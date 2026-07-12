package com.lotus.hazchemassistant.common.result;

import lombok.Getter;

/**
 * 统一响应状态码
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAILED(500, "操作失败"),
    VALIDATE_FAILED(400, "参数校验失败"),
    NOT_FOUND(404, "资源不存在"),

    // 文档/OSS 相关 2xxx
    FILE_UPLOAD_ERROR(2001, "文件上传失败"),
    FILE_NOT_FOUND(2002, "文件不存在"),
    FILE_TYPE_NOT_ALLOWED(2003, "文件类型不允许");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
