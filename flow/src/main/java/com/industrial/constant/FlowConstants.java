package com.industrial.constant;

public final class FlowConstants {

    private FlowConstants() {
    }

    // 连接端口类型
    public static final String CONNECTION_NORMAL = "normal";
    public static final String CONNECTION_TRUE = "true";
    public static final String CONNECTION_FALSE = "false";

    // 节点类型
    public static final String NODE_TYPE_START = "start";
    public static final String NODE_TYPE_END = "end";
    public static final String NODE_TYPE_DELAY = "delay";
    public static final String NODE_TYPE_IF = "condition";
    public static final String NODE_TYPE_MOCK_VALUE = "mock_value";
    public static final String NODE_TYPE_CALL_FLOW = "call_flow";
    public static final String NODE_TYPE_TRIGGER_FLOW = "trigger_flow";
    public static final String NODE_TYPE_MODBUS_READ = "modbus_tcp_read";
    public static final String NODE_TYPE_MODBUS_WRITE = "modbus_tcp_write";
    public static final String NODE_TYPE_TCP_READ = "tcp_read";
    public static final String NODE_TYPE_TCP_WRITE = "tcp_write";
    public static final String NODE_TYPE_TTL_WRITE = "ttl_write";
    public static final String NODE_TYPE_TTL_READ = "ttl_read";
    public static final String NODE_TYPE_CALCULATE = "compute";
    public static final String NODE_TYPE_VARIABLES_UPDATE = "value_bind";

    // 流程触发方式
    public static final String TRIGGER_TYPE_LOOP = "loop";
    public static final String TRIGGER_TYPE_CALL = "call";
    public static final String TRIGGER_TYPE_TRIGGER = "trigger";

    // 变量类型
    public static final String VAR_TYPE_STRING = "string";
    public static final String VAR_TYPE_NUMBER = "number";
    public static final String VAR_TYPE_BOOLEAN = "boolean";
    public static final String VAR_TYPE_OBJECT = "object";
    public static final String VAR_TYPE_ARRAY = "array";

    // 执行状态
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_RUNNING = "running";
    public static final String STATUS_SUCCESS = "success";
    public static final String STATUS_FAILED = "failed";
    public static final String STATUS_CANCELLED = "cancelled";

    // 节点状态
    public static final String NODE_STATUS_WAITING = "waiting";
    public static final String NODE_STATUS_EXECUTING = "executing";
    public static final String NODE_STATUS_COMPLETED = "completed";
    public static final String NODE_STATUS_FAILED = "failed";

    // 文件名称
    public static final String FILE_PROJECT_INDEX = "project_index.json";
    public static final String FILE_FLOW_INDEX = "flows_index.json";
    public static final String FILE_PROJECT_INFO = "project.json";
    public static final String FILE_EXECUTION_RECORD_PREFIX = "execution_";

    // 变量相关
    public static final String VARIABLE_REFERENCE_SEPARATOR = ":";
    public static final String GLOBAL_VARIABLE_PREFIX = "global:";
    public static final String FIELD_CURRENT_VALUE = "currentValue";
    public static final String FIELD_DEFAULT_VALUE = "defaultValue";

    // 其他常量（默认常量值，实际可配置项请参考 FlowEngineConfig）
    public static final long DEFAULT_EXECUTION_TIMEOUT = 0;
    public static final long SUBFLOW_SYNC_TIMEOUT_MS_DEFAULT = 60000;
    public static final long SUBFLOW_POLL_INTERVAL_MS_DEFAULT = 100;
    public static final String CSV_EXTENSION = ".csv";

    // 以下常量已移至 FlowEngineConfig，可通过配置文件覆盖：
    // - subflowSyncTimeoutMs: 子流程同步超时时间（毫秒），默认 60000
    // - subflowPollIntervalMs: 子流程轮询间隔（毫秒），默认 100
}
