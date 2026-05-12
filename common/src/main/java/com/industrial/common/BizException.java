package com.industrial.common;

import com.industrial.common.enums.ResultCode;
import lombok.Getter;

/**
 * 业务异常
 */
@Getter
public class BizException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    /** 错误码 */
    private final int code;
    
    /** 错误消息 */
    private final String message;
    
    public BizException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
        this.message = resultCode.getMessage();
    }
    
    public BizException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
        this.message = message;
    }
    
    public BizException(ResultCode resultCode, Throwable cause) {
        super(resultCode.getMessage(), cause);
        this.code = resultCode.getCode();
        this.message = resultCode.getMessage();
    }
    
    public BizException(ResultCode resultCode, String message, Throwable cause) {
        super(message, cause);
        this.code = resultCode.getCode();
        this.message = message;
    }
    
    public BizException(int code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }
    
    public BizException(int code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.message = message;
    }
    
    /**
     * 工作流不存在
     */
    public static BizException workflowNotFound(String workflowId) {
        return new BizException(ResultCode.WORKFLOW_NOT_FOUND, "工作流不存在: " + workflowId);
    }
    
    /**
     * 工作流节点不存在
     */
    public static BizException workflowNodeNotFound(String nodeId) {
        return new BizException(ResultCode.WORKFLOW_NODE_NOT_FOUND, "工作流节点不存在: " + nodeId);
    }
    
    /**
     * 设备不存在
     */
    public static BizException deviceNotFound(String deviceId) {
        return new BizException(ResultCode.DEVICE_NOT_FOUND, "设备不存在: " + deviceId);
    }
    
    /**
     * 设备变量不存在
     */
    public static BizException deviceVariableNotFound(String varName) {
        return new BizException(ResultCode.DEVICE_VARIABLE_NOT_FOUND, "设备变量不存在: " + varName);
    }
    
    /**
     * 变量不存在
     */
    public static BizException variableNotFound(String varName) {
        return new BizException(ResultCode.VARIABLE_NOT_FOUND, "变量不存在: " + varName);
    }
    
    /**
     * 参数验证失败
     */
    public static BizException validateFailed(String message) {
        return new BizException(ResultCode.VALIDATE_FAILED, message);
    }
    
    /**
     * 项目不存在
     */
    public static BizException projectNotFound(String projectId) {
        return new BizException(ResultCode.PROJECT_NOT_FOUND, "项目不存在: " + projectId);
    }
}
