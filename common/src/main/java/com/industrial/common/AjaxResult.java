package com.industrial.common;

import com.industrial.common.enums.ResultCode;
import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果
 */
@Data
public class AjaxResult<T> implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /** 状态码 */
    private int code;
    
    /** 消息 */
    private String message;
    
    /** 数据 */
    private T data;
    
    /** 时间戳 */
    private long timestamp;
    
    /** 请求ID */
    private String requestId;
    
    public AjaxResult() {
        this.timestamp = System.currentTimeMillis();
        this.requestId = generateRequestId();
    }
    
    public AjaxResult(int code, String message) {
        this();
        this.code = code;
        this.message = message;
    }
    
    public AjaxResult(int code, String message, T data) {
        this(code, message);
        this.data = data;
    }
    
    public AjaxResult(ResultCode resultCode) {
        this();
        this.code = resultCode.getCode();
        this.message = resultCode.getMessage();
    }
    
    public AjaxResult(ResultCode resultCode, T data) {
        this(resultCode);
        this.data = data;
    }
    
    /**
     * 生成请求ID
     */
    private String generateRequestId() {
        return System.currentTimeMillis() + "-" + Integer.toHexString((int)(Math.random() * 0xFFFF));
    }
    
    // ==================== 成功响应 ====================
    
    public static <T> AjaxResult<T> success() {
        return new AjaxResult<>(ResultCode.SUCCESS);
    }
    
    public static <T> AjaxResult<T> success(T data) {
        return new AjaxResult<>(ResultCode.SUCCESS, data);
    }
    
    public static <T> AjaxResult<T> success(String message, T data) {
        AjaxResult<T> result = new AjaxResult<>(ResultCode.SUCCESS);
        result.setMessage(message);
        result.setData(data);
        return result;
    }
    
    public static <T> AjaxResult<T> success(String message) {
        AjaxResult<T> result = new AjaxResult<>(ResultCode.SUCCESS);
        result.setMessage(message);
        return result;
    }
    
    // ==================== 错误响应 ====================
    
    public static <T> AjaxResult<T> error(ResultCode resultCode) {
        return new AjaxResult<>(resultCode);
    }
    
    public static <T> AjaxResult<T> error(ResultCode resultCode, String message) {
        AjaxResult<T> result = new AjaxResult<>(resultCode);
        result.setMessage(message);
        return result;
    }
    
    public static <T> AjaxResult<T> error(int code, String message) {
        return new AjaxResult<>(code, message);
    }
    
    public static <T> AjaxResult<T> error(String message) {
        AjaxResult<T> result = new AjaxResult<>(ResultCode.VALIDATE_FAILED);
        result.setMessage(message);
        return result;
    }
    
    public static <T> AjaxResult<T> error(String message, T data) {
        AjaxResult<T> result = new AjaxResult<>(ResultCode.VALIDATE_FAILED);
        result.setMessage(message);
        result.setData(data);
        return result;
    }
    
    public static <T> AjaxResult<T> businessError(String message) {
        return error(ResultCode.VALIDATE_FAILED.getCode(), message);
    }
    
    public static <T> AjaxResult<T> notFound(String message) {
        return error(ResultCode.NOT_FOUND.getCode(), message);
    }
    
    public static <T> AjaxResult<T> serverError(String message) {
        return error(ResultCode.INTERNAL_ERROR.getCode(), message);
    }
    
    // ==================== 项目相关错误 ====================
    
    public static <T> AjaxResult<T> projectNotFound(String projectId) {
        return error(ResultCode.PROJECT_NOT_FOUND.getCode(), "项目不存在: " + projectId);
    }
    
    public static <T> AjaxResult<T> projectAlreadyExists(String projectId) {
        return error(ResultCode.PROJECT_ALREADY_EXISTS.getCode(), "项目已存在: " + projectId);
    }
    
    // ==================== 节点相关错误 ====================
    
    public static <T> AjaxResult<T> nodeNotFound(String tag) {
        return error(ResultCode.NODE_NOT_FOUND.getCode(), "节点类型不存在: " + tag);
    }
    
    // ==================== 流程相关错误 ====================
    
    public static <T> AjaxResult<T> flowNotFound(String flowId) {
        return error(ResultCode.FLOW_NOT_FOUND.getCode(), "流程不存在: " + flowId);
    }
    
    // ==================== 分页响应 ====================
    
    public static <T> AjaxResult<PageResult<T>> page(PageResult<T> pageResult) {
        return success(pageResult);
    }
    
    public static <T> AjaxResult<PageResult<T>> page(PageResult<T> pageResult, String message) {
        return success(message, pageResult);
    }
    
    // ==================== 工具方法 ====================
    
    /**
     * 判断是否成功
     */
    public boolean isSuccess() {
        return code == ResultCode.SUCCESS.getCode();
    }
    
    /**
     * 判断是否为客户端错误
     */
    public boolean isClientError() {
        return code >= 400 && code < 500;
    }
    
    /**
     * 判断是否为服务端错误
     */
    public boolean isServerError() {
        return code >= 500;
    }
    
    /**
     * 获取状态码描述
     */
    public String getStatusText() {
        if (isSuccess()) return "成功";
        if (isClientError()) return "客户端错误";
        if (isServerError()) return "服务端错误";
        return "业务错误";
    }
}
