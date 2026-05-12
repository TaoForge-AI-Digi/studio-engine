package com.industrial.constant;

public final class FlowErrorMessages {

    private FlowErrorMessages() {
    }

    // 通用错误
    public static final String NULL = "不能为空";
    public static final String NOT_FOUND = "不存在";

    // 节点配置错误
    public static final String CONFIG_NULL = "配置不能为空";
    public static final String CONFIG_MISSING_CONDITION = "缺少condition参数";
    public static final String CONFIG_MISSING_FLOW_ID = "缺少flowId参数";
    public static final String CONFIG_MISSING_TIME = "缺少time参数";
    public static final String CONFIG_INVALID_DELAY_TIME = "延迟时间格式错误";
    public static final String CONFIG_NEGATIVE_DELAY_TIME = "延迟时间不能为负数";
    public static final String CONFIG_MISSING_DURATION = "缺少duration参数";
    public static final String CONFIG_NEGATIVE_DURATION = "延迟时间不能为负数";
    public static final String CONFIG_MISSING_UNIT = "缺少unit参数";
    public static final String CONFIG_INVALID_UNIT = "时间单位无效，支持: ms(毫秒), s(秒), m(分钟), h(小时)";
    public static final String CONFIG_MISSING_DEVICE_ID = "设备ID不能为空";
    public static final String CONFIG_MISSING_VARIABLE_NAME = "变量名称不能为空";
    public static final String CONFIG_MISSING_WRITE_VALUE = "写入值不能为空";
    public static final String CONFIG_MISSING_WRITE_CONTENT = "写入内容不能为空";
    public static final String NODE_CONFIG_NOT_EXISTS = "节点配置不存在";
    public static final String NODE_NOT_EXISTS = "节点不存在";
    public static final String DEVICE_NOT_FOUND = "设备不存在";

    // 流程执行错误
    public static final String FLOW_EXECUTION_FAILED = "流程执行失败";
    public static final String FLOW_EXECUTION_TIMEOUT = "流程执行超时";
    public static final String NO_NODES = "流程没有节点";

    // 子流程错误
    public static final String SUBFLOW_EXECUTION_FAILED = "子流程执行失败: ";
    public static final String SUBFLOW_EXECUTION_TIMEOUT = "子流程执行超时: ";
    public static final String LOOP_FLOW_NOT_ALLOWED = "循环流程由系统自动循环执行";
    public static final String CIRCULAR_CALL_DETECTED = "检测到循环调用: ";
    public static final String CALL_CHAIN_TOO_DEEP = "调用链过深，最大深度: ";

    // 表达式错误
    public static final String EXPRESSION_UNRESOLVED = "条件表达式包含无法解析的变量";
    public static final String EXPRESSION_INVALID = "表达式格式错误";

    // 节点状态错误
    public static final String NODE_EXECUTION_FAILED = "节点执行失败";
    public static final String NODE_NOT_REGISTERED = "节点未注册: ";

    // 计算错误
    public static final String DIVISION_BY_ZERO = "除数不能为零";
    public static final String EXPRESSION_PARSE_ERROR = "无法解析的计算表达式: ";

    // 全局变量错误
    public static final String GLOBAL_VARIABLE_NOT_FOUND = "全局变量不存在: ";
    public static final String GLOBAL_VARIABLE_UPDATE_FAILED = "更新全局变量失败: ";

    // 辅助方法
    public static String missingParameter(String paramName) {
        return "缺少" + paramName + "参数";
    }

    public static String invalidParameter(String paramName) {
        return paramName + "参数格式错误";
    }

    public static String notFound(String type, String id) {
        return type + "不存在: " + id;
    }

    public static String nodeNotRegistered(String nodeType, String flowId, Integer nodeSeq) {
        return String.format("节点类型[%s]未注册，flowId=%s, nodeSeq=%s", nodeType, flowId, nodeSeq);
    }

    public static String executionFailed(String message) {
        return "流程执行失败: " + message;
    }

    public static String subflowTimeout(String flowId) {
        return "子流程执行超时: " + flowId;
    }
}
