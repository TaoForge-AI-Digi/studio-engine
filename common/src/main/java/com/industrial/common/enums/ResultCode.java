package com.industrial.common.enums;

/**
 * 业务结果码枚举
 */
public enum ResultCode {
    
    // 成功
    SUCCESS(200, "操作成功"),
    
    // 客户端错误 4xx
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权"),
    FORBIDDEN(403, "禁止访问"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),
    CONFLICT(409, "资源冲突"),
    VALIDATE_FAILED(422, "数据验证失败"),
    
    // 服务端错误 5xx
    INTERNAL_ERROR(500, "服务器内部错误"),
    NOT_IMPLEMENTED(501, "功能未实现"),
    SERVICE_UNAVAILABLE(503, "服务不可用"),
    
    // 业务错误 1xxx
    BUSINESS_ERROR(1000, "业务错误"),
    WORKFLOW_NOT_FOUND(1001, "工作流不存在"),
    WORKFLOW_RUNNING(1002, "工作流正在运行"),
    WORKFLOW_NOT_DEPLOYED(1003, "工作流未部署"),
    WORKFLOW_ALREADY_DEPLOYED(1004, "工作流已部署"),
    WORKFLOW_DEPLOY_FAILED(1005, "工作流部署失败"),
    WORKFLOW_EXECUTE_FAILED(1006, "工作流执行失败"),
    WORKFLOW_NODE_NOT_FOUND(1007, "工作流节点不存在"),
    WORKFLOW_NODE_EXECUTE_FAILED(1008, "工作流节点执行失败"),
    
    DEVICE_NOT_FOUND(2001, "设备不存在"),
    DEVICE_OFFLINE(2002, "设备离线"),
    DEVICE_CONNECT_FAILED(2003, "设备连接失败"),
    DEVICE_READ_FAILED(2004, "设备读取失败"),
    DEVICE_WRITE_FAILED(2005, "设备写入失败"),
    DEVICE_VARIABLE_NOT_FOUND(2006, "设备变量不存在"),
    
    VARIABLE_NOT_FOUND(3001, "变量不存在"),
    VARIABLE_NAME_DUPLICATED(3002, "变量名重复"),
    VARIABLE_VALUE_INVALID(3003, "变量值无效"),
    
    // 项目错误 400x
    PROJECT_NOT_FOUND(4001, "项目不存在"),
    PROJECT_ALREADY_EXISTS(4002, "项目已存在"),
    PROJECT_CREATE_FAILED(4003, "项目创建失败"),
    PROJECT_UPDATE_FAILED(4004, "项目更新失败"),
    PROJECT_DELETE_FAILED(4005, "项目删除失败"),
    
    // 节点错误 500x
    NODE_NOT_FOUND(5001, "节点类型不存在"),
    NODE_SCHEMA_NOT_FOUND(5002, "节点Schema不存在"),
    
    // 流程错误 600x
    FLOW_NOT_FOUND(6001, "流程不存在"),
    FLOW_ALREADY_EXISTS(6002, "流程已存在"),
    FLOW_CREATE_FAILED(6003, "流程创建失败"),
    FLOW_UPDATE_FAILED(6004, "流程更新失败"),
    FLOW_DELETE_FAILED(6005, "流程删除失败"),
    FLOW_EXECUTION_FAILED(6006, "流程执行失败"),
    FLOW_LOOP_NOT_ALLOWED(6007, "不能触发/调用循环流程"),
    FLOW_NODE_NOT_REGISTERED(6008, "节点类型未注册"),
    FLOW_NODE_EXECUTION_FAILED(6009, "流程节点执行失败"),
    FLOW_EXECUTION_TIMEOUT(6010, "流程执行超时"),
    FLOW_NO_NODES(6011, "流程没有节点"),
    FLOW_EXECUTION_CANCELLED(6012, "流程执行已取消"),
    FLOW_LOOP_ALREADY_RUNNING(6013, "循环流程已在运行中"),
    FLOW_CIRCULAR_CALL_DETECTED(6014, "检测到循环调用链"),

    // 执行记录错误 650x
    RECORD_SAVE_FAILED(6501, "执行记录保存失败"),
    RECORD_READ_FAILED(6502, "执行记录读取失败"),
    
    // 通用错误
    FILE_WRITE_ERROR(9001, "文件写入错误"),
    FILE_READ_ERROR(9002, "文件读取错误"),
    DATA_PARSE_ERROR(9003, "数据解析错误"),
    SERIALIZATION_ERROR(9004, "序列化错误");
    
    private final int code;
    private final String message;
    
    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
    
    public int getCode() {
        return code;
    }
    
    public String getMessage() {
        return message;
    }
    
    public boolean isSuccess() {
        return this == SUCCESS;
    }
    
    public boolean isClientError() {
        return code >= 400 && code < 500;
    }
    
    public boolean isServerError() {
        return code >= 500;
    }
    
    public boolean isBusinessError() {
        return code >= 1000 && code < 9000;
    }
}
