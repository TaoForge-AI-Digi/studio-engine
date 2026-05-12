package com.industrial.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 应用统一配置类
 * 用于读取application.yml中的app.*配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppConfig {

    private String dataPath = "./data";
    private String deviceDataPath = "./data/devices";
    private String workflowDataPath = "./data/workflows";
    private String variableDataPath = "./data/variables";

    /** 设备默认配置 */
    private DeviceConfig device = new DeviceConfig();

    /** 工作流/流程配置 */
    private FlowConfig flow = new FlowConfig();

    /** MQTT默认配置 */
    private MqttConfig mqtt = new MqttConfig();

    /** HTTP默认配置 */
    private HttpConfig http = new HttpConfig();

    /** TCP默认配置 */
    private TcpConfig tcp = new TcpConfig();

    /** Modbus默认配置 */
    private ModbusConfig modbus = new ModbusConfig();

    /** 日志配置 */
    private LogConfig log = new LogConfig();

    // ==================== 内部配置类 ====================

    @Data
    public static class DeviceConfig {
        /** 设备默认超时时间（毫秒） */
        private int defaultTimeout = 5000;
        /** 最大重试次数 */
        private int maxRetryCount = 3;
        /** 是否自动重连 */
        private boolean autoReconnect = true;
        /** 连接池大小 */
        private int connectionPoolSize = 10;
    }

    @Data
    public static class FlowConfig {
        /** 数据存储路径 */
        private String dataPath = "./data/projects";
        /** 执行记录存储路径 */
        private String executionRecordPath = "./data/execution-records";
        /** 循环执行检查间隔（毫秒） */
        private long loopCheckInterval = 5000;
        /** 循环流程执行间隔（毫秒） */
        private long loopExecutionInterval = 100;
        /** 执行线程池核心大小 */
        private int executorCorePoolSize = 10;
        /** 执行线程池最大大小 */
        private int executorMaxPoolSize = 50;
        /** 执行线程池队列容量 */
        private int executorQueueCapacity = 1000;
        /** 执行线程池空闲保活时间（秒） */
        private int executorKeepAliveSeconds = 60;
        /** WebSocket推送超时时间（毫秒） */
        private long websocketPushTimeout = 5000;

        /**
         * 获取项目路径
         */
        public String getProjectPath(String projectId) {
            return dataPath + "/" + projectId;
        }

        /**
         * 获取项目索引文件路径
         */
        public String getProjectIndexPath() {
            return dataPath + "/project_index.json";
        }

        /**
         * 获取流程文件路径
         */
        public String getFlowPath(String projectId, String flowId) {
            return dataPath + "/" + projectId + "/flows/" + flowId + ".json";
        }

        /**
         * 获取流程索引文件路径
         */
        public String getFlowIndexPath(String projectId) {
            return dataPath + "/" + projectId + "/flows_index.json";
        }

        /**
         * 获取项目信息文件路径
         */
        public String getProjectInfoPath(String projectId) {
            return dataPath + "/" + projectId + "/project.json";
        }
    }

    @Data
    public static class MqttConfig {
        /** 默认Broker地址 */
        private String defaultBroker = "tcp://localhost:1883";
        /** 默认QoS */
        private int defaultQos = 1;
        /** 保活间隔（秒） */
        private int keepAlive = 60;
        /** 超时时间（毫秒） */
        private int timeout = 30000;
        /** 最大重连次数 */
        private int maxReconnectAttempts = 10;
    }

    @Data
    public static class HttpConfig {
        /** 默认URL */
        private String defaultUrl = "http://localhost";
        /** 默认超时时间（毫秒） */
        private int defaultTimeout = 30000;
    }

    @Data
    public static class TcpConfig {
        /** 默认主机 */
        private String defaultHost = "127.0.0.1";
        /** 默认端口 */
        private int defaultPort = 502;
        /** 默认编码 */
        private String defaultEncoding = "UTF-8";
        /** 默认超时时间（毫秒） */
        private int defaultTimeout = 5000;
    }

    @Data
    public static class ModbusConfig {
        /** 默认主机 */
        private String defaultHost = "127.0.0.1";
        /** 默认端口 */
        private int defaultPort = 502;
        /** 默认波特率 */
        private int defaultBaudRate = 9600;
        /** 默认单元ID */
        private int defaultUnitId = 1;
        /** 默认超时时间（毫秒） */
        private int defaultTimeout = 5000;
    }

    @Data
    public static class LogConfig {
        /** 是否启用Debug日志 */
        private boolean debugEnabled = false;
        /** 日志保留天数 */
        private int retentionDays = 30;
        /** 最大文件大小（MB） */
        private int maxFileSize = 100;
        /** 最大备份索引 */
        private int maxBackupIndex = 10;
    }
}
