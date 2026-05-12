package com.industrial.common;

import com.industrial.common.enums.ResultCode;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 业务异常
 */
@Getter
public class BusinessException extends RuntimeException {
    
    private static final Logger log = LoggerFactory.getLogger(BusinessException.class);
    
    private final int code;
    private final String errorCode;
    
    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
        this.errorCode = resultCode.name();
        log.warn("业务异常: [{}] {}", errorCode, resultCode.getMessage());
    }
    
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
        this.errorCode = "BUSINESS_ERROR";
        log.warn("业务异常: {}", message);
    }
    
    public BusinessException(String message) {
        super(message);
        this.code = ResultCode.BUSINESS_ERROR.getCode();
        this.errorCode = "BUSINESS_ERROR";
        log.warn("业务异常: {}", message);
    }
    
    public BusinessException(ResultCode resultCode, String detailMessage) {
        super(resultCode.getMessage() + ": " + detailMessage);
        this.code = resultCode.getCode();
        this.errorCode = resultCode.name();
        log.warn("业务异常: [{}] {} - {}", errorCode, resultCode.getMessage(), detailMessage);
    }
    
    public BusinessException(ResultCode resultCode, Throwable cause) {
        super(resultCode.getMessage(), cause);
        this.code = resultCode.getCode();
        this.errorCode = resultCode.name();
        log.error("业务异常: [{}] {}", errorCode, resultCode.getMessage(), cause);
    }
}
