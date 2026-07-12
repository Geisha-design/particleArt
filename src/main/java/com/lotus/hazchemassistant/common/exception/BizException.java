package com.lotus.hazchemassistant.common.exception;

import com.lotus.hazchemassistant.common.result.ResultCode;
import lombok.Getter;

/**
 * 业务异常，由 Service 层主动抛出，全局异常处理器统一捕获
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        super(message);
        this.code = ResultCode.FAILED.getCode();
    }

    public BizException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }
}
