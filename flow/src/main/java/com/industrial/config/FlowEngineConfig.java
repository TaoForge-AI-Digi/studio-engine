package com.industrial.config;

import com.industrial.common.BizException;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * ============================================================
 * 流程引擎配置类 (Flow Engine Configuration)
 * ============================================================
 *
 * 【职责说明】
 * FlowEngineConfig 是流程引擎的配置类，
 * 用于读取 application.yml 中的 app.flow 配置项。
 *
 * 【配置前缀】
 *
 * 配置项前缀: app.flow.*
 *
 * 【配置项说明】
 *
 * | 配置项 | 类型 | 默认值 | 说明 |
 * |--------|------|--------|------|
 * | execution-record-path | String | ./data/execution-records | 执行记录存储路径 |
 * | loop-check-interval | long | 5000 | 循环执行检查间隔(毫秒) |
 * | loop-execution-interval | long | 100 | 循环流程执行间隔(毫秒) |
 * | executor-core-pool-size | int | 10 | 执行线程池核心大小 |
 * | executor-max-pool-size | int | 50 | 执行线程池最大大小 |
 * | executor-queue-capacity | int | 1000 | 执行线程池队列容量 |
 * | executor-keep-alive-seconds | int | 60 | 执行线程池空闲保活时间(秒) |
 * | loop-check-interval | long | 5000 | 循环执行检查间隔(毫秒) |
 * | loop-execution-interval | long | 100 | 循环流程执行间隔(毫秒) |
 * | websocket-push-timeout | long | 5000 | WebSocket推送超时时间(毫秒) |
 *
 * 【数据路径结构】
 *
 *  data/projects/
 *  ├── {projectId}/
 *  │   ├── project.json          # 项目信息
 *  │   ├── flows/
 *  │   │   ├── {flowId}.json     # 流程定义
 *  │   │   └── flows_index.json  # 流程索引
 *  │   └── variables/
 *  │       └── {variableId}.json # 全局变量
 *  │
 *  project_index.json            # 项目索引
 *
 * 【文件路径方法】
 *
 * | 方法 | 返回路径 |
 * |------|----------|
 * | getProjectPath(projectId) | ./data/projects/{projectId} |
 * | getProjectIndexPath() | ./data/projects/project_index.json |
 * | getFlowPath(projectId, flowId) | ./data/projects/{projectId}/flows/{flowId}.json |
 * | getFlowIndexPath(projectId) | ./data/projects/{projectId}/flows/flows_index.json |
 * | getProjectInfoPath(projectId) | ./data/projects/{projectId}/project.json |
 * | getVariablesPath(projectId) | ./data/projects/{projectId}/variables |
 * | getVariableFilePath(projectId, variableId) | ./data/projects/{projectId}/variables/{variableId}.json |
 *
 * 【ID安全验证】
 *
 * 所有ID参数都会经过安全验证：
 * - 不能为空
 * - 只允许字母、数字、下划线和连字符
 * - 正则: ^[a-zA-Z0-9_-]+$
 *
 * 【使用示例】
 *
 * ```yaml
 * # application.yml
 * app:
 *   flow:
 *     execution-record-path: ./data/execution-records
 *     loop-check-interval: 5000
 *     executor-core-pool-size: 10
 *     executor-max-pool-size: 50
 * ```
 *
 * ```java
 * // 注入配置
 * @Autowired
 * private FlowEngineConfig config;
 *
 * // 使用配置
 * String flowPath = config.getFlowPath("project1", "flow1");
 * String varPath = FlowEngineConfig.getVariableFilePath("project1", "var1");
 * ```
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.flow")
public class FlowEngineConfig {

    private static final Pattern SAFE_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]+$");
    private static final String DATA_PATH = "./data/projects";

    /**
     * 获取数据根路径
     */
    public String getDataPath() {
        return DATA_PATH;
    }

    /**
     * 执行记录存储路径
     */
    private String executionRecordPath = "./data/execution-records";

    /**
     * 循环执行检查间隔（毫秒）
     */
    private long loopCheckInterval = 5000;

    /**
     * 循环流程执行间隔（毫秒）
     * 防止执行过快导致线程池爆炸
     */
    private long loopExecutionInterval = 100;

    /**
     * 执行线程池核心大小
     */
    private int executorCorePoolSize = 10;

    /**
     * 执行线程池最大大小
     */
    private int executorMaxPoolSize = 50;

    /**
     * 执行线程池队列容量
     */
    private int executorQueueCapacity = 1000;

    /**
     * 执行线程池空闲保活时间（秒）
     */
    private int executorKeepAliveSeconds = 60;

    /**
     * WebSocket推送超时时间（毫秒）
     */
    private long websocketPushTimeout = 5000;

    /**
     * 流程定义缓存容量上限
     */
    private int flowCacheMaxSize = 100;

    /**
     * 流程定义缓存TTL（分钟）
     */
    private int flowCacheTtlMinutes = 30;

    /**
     * 流程索引缓存容量上限
     */
    private int flowIndexCacheMaxSize = 50;

    /**
     * 流程索引缓存TTL（分钟）
     */
    private int flowIndexCacheTtlMinutes = 10;

    /**
     * 子流程同步执行超时时间（毫秒）
     */
    private long subflowSyncTimeoutMs = 60000;

    /**
     * 子流程完成检测间隔（毫秒）
     */
    private long subflowPollIntervalMs = 100;

    /**
     * 通知功能是否启用
     */
    private boolean notificationEnabled = true;

    /**
     * 是否启用文件变更自动检测
     */
    private boolean fileChangeDetectionEnabled = true;

    /**
     * 文件变更检测间隔（毫秒），默认5秒
     */
    private long fileChangeCheckIntervalMs = 5000;

    /**
     * 获取项目路径
     */
    public String getProjectPath(String projectId) {
        validateId(projectId, "项目ID");
        return DATA_PATH + "/" + projectId;
    }

    /**
     * 获取项目索引文件路径
     */
    public String getProjectIndexPath() {
        return DATA_PATH + "/project_index.json";
    }

    /**
     * 获取流程文件路径
     */
    public String getFlowPath(String projectId, String flowId) {
        validateId(projectId, "项目ID");
        validateId(flowId, "流程ID");
        return DATA_PATH + "/" + projectId + "/flows/" + flowId + ".json";
    }

    /**
     * 获取流程索引文件路径
     */
    public String getFlowIndexPath(String projectId) {
        validateId(projectId, "项目ID");
        return DATA_PATH + "/" + projectId + "/flows_index.json";
    }

    /**
     * 获取项目信息文件路径
     */
    public String getProjectInfoPath(String projectId) {
        validateId(projectId, "项目ID");
        return DATA_PATH + "/" + projectId + "/project.json";
    }

    /**
     * 获取项目 variables 文件夹路径
     */
    public String getVariablesPath(String projectId) {
        validateId(projectId, "项目ID");
        return DATA_PATH + "/" + projectId + "/variables";
    }

    /**
     * 获取指定变量的文件路径
     */
    public static String getVariableFilePath(String projectId, String variableId) {
        validateId(projectId, "项目ID");
        validateId(variableId, "变量ID");
        return DATA_PATH + "/" + projectId + "/variables/" + variableId + ".json";
    }

    /**
     * 验证ID是否安全
     */
    private static void validateId(String id, String fieldName) {
        if (id == null || id.isEmpty()) {
            throw BizException.validateFailed(fieldName + "不能为空");
        }
        if (!SAFE_ID_PATTERN.matcher(id).matches()) {
            throw BizException.validateFailed(fieldName + "格式无效，只允许字母、数字、下划线和连字符");
        }
    }

}
