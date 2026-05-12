package com.industrial.context;

import com.industrial.constant.FlowConstants;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ============================================================
 * 流程变量缓存 (Flow Variable Cache)
 * ============================================================
 *
 * 【职责说明】
 * FlowVariableCache 是流程执行引擎的变量存储组件，
 * 负责存储和管理流程执行过程中各节点的输出变量。
 *
 * 【变量存储机制】
 *
 * 1. 变量标识
 *    - 变量通过 key 进行唯一标识
 *    - key 格式: flowId:nodeSeq:varName
 *    - 示例: "myFlow:1:temperature" 表示 myFlow 流程中节点1的 temperature 变量
 *
 * 2. 存储结构
 *    - 使用 ConcurrentHashMap 存储所有变量
 *    - 支持高并发读写操作
 *    - key-value 形式存储: String -> Object
 *
 * 3. 变量类型支持
 *    - 存储任意 Object 类型
 *    - 支持基本类型（会自动装箱）
 *    - 支持 Map、List 等复杂类型
 *    - 支持 null 值
 *
 * 【使用场景】
 *
 * 1. 节点输出存储
 *    - 节点执行完成后，将输出变量存入缓存
 *    - 使用 putAll() 批量存储
 *
 * 2. 变量查询
 *    - 使用 get() 获取指定变量
 *    - 使用 getOrDefault() 获取变量，不存在时返回默认值
 *    - 使用 getAs() 获取并转换类型
 *
 * 3. 流程数据清理
 *    - 使用 clearFlow() 清理指定流程的所有变量
 *    - 使用 clearAll() 清理所有变量
 *
 * 【线程安全性】
 *
 * - 使用 ConcurrentHashMap 保证线程安全
 * - 所有操作均无锁化，适合高并发场景
 * - 适合在多线程流程执行中使用
 *
 * @author Industrial Team
 * @version 1.0
 */
@Slf4j
@Getter
public class FlowVariableCache {

    /**
     * 变量存储表
     *
     * key 格式: flowId:nodeSeq:varName
     * 示例: "myFlow:1:result" 表示 myFlow 流程节点1的 result 变量
     */
    private final Map<String, Object> variables = new ConcurrentHashMap<>();

    /**
     * 构造变量缓存的key
     *
     * 统一 key 格式便于变量的存储和检索。
     *
     * 【key格式】
     * flowId:nodeSeq:varName
     *
     * 【示例】
     * makeKey("myFlow", 1, "temperature") -> "myFlow:1:temperature"
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varName 变量名
     * @return 格式化的key字符串
     */
    public static String makeKey(String flowId, int nodeSeq, String varName) {
        return flowId + FlowConstants.VARIABLE_REFERENCE_SEPARATOR + nodeSeq +
               FlowConstants.VARIABLE_REFERENCE_SEPARATOR + varName;
    }

    /**
     * 存储单个变量
     *
     * 将变量的 key 和 value 存入缓存。
     * 如果 key 已存在，会覆盖原有值。
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varName 变量名
     * @param value 变量值
     */
    public void put(String flowId, int nodeSeq, String varName, Object value) {
        variables.put(makeKey(flowId, nodeSeq, varName), value);
    }

    /**
     * 获取变量值
     *
     * 根据 flowId、nodeSeq 和 varName 获取对应的变量值。
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varName 变量名
     * @return 变量值，如果不存在返回 null
     */
    public Object get(String flowId, int nodeSeq, String varName) {
        return variables.get(makeKey(flowId, nodeSeq, varName));
    }

    /**
     * 获取变量值，如果不存在返回默认值
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varName 变量名
     * @param defaultVal 默认值
     * @return 变量值或默认值
     */
    public Object getOrDefault(String flowId, int nodeSeq, String varName, Object defaultVal) {
        Object value = get(flowId, nodeSeq, varName);
        return value != null ? value : defaultVal;
    }

    /**
     * 获取变量值并转换为指定类型
     *
     * 如果变量值存在且类型匹配，返回转换后的值。
     * 如果变量值不存在或类型不匹配，返回 null。
     *
     * 【使用示例】
     * Integer count = cache.getAs("flow1", 1, "count", Integer.class);
     *
     * @param <T> 期望的类型
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varName 变量名
     * @param clazz 目标类型 Class 对象
     * @return 转换后的值，或 null
     */
    @SuppressWarnings("unchecked")
    public <T> T getAs(String flowId, int nodeSeq, String varName, Class<T> clazz) {
        Object value = get(flowId, nodeSeq, varName);
        if (value == null || !clazz.isInstance(value)) {
            return null;
        }
        return (T) value;
    }

    /**
     * 批量存储变量
     *
     * 将 Map 中的所有变量存储到缓存中。
     *
     * 【使用场景】
     * - 节点执行完成后，批量存储输出变量
     * - context.putNodeOutputs(nodeSeq, outputs)
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varMap 变量映射表
     */
    public void putAll(String flowId, int nodeSeq, Map<String, Object> varMap) {
        if (varMap != null && !varMap.isEmpty()) {
            varMap.forEach((varName, value) -> put(flowId, nodeSeq, varName, value));
        }
    }

    /**
     * 检查变量是否存在
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varName 变量名
     * @return true 如果变量存在
     */
    public boolean contains(String flowId, int nodeSeq, String varName) {
        return variables.containsKey(makeKey(flowId, nodeSeq, varName));
    }

    /**
     * 获取流程的所有变量
     *
     * 返回指定流程下的所有变量，key 格式为 nodeSeq:varName。
     *
     * 【返回值示例】
     * {
     *   "1:temperature": 25.5,
     *   "1:humidity": 60,
     *   "2:status": "ok"
     * }
     *
     * @param flowId 流程ID
     * @return 流程变量映射表
     */
    public Map<String, Object> getFlowVariables(String flowId) {
        String prefix = flowId + FlowConstants.VARIABLE_REFERENCE_SEPARATOR;
        Map<String, Object> result = new ConcurrentHashMap<>();

        variables.forEach((key, value) -> {
            if (key.startsWith(prefix)) {
                // 去掉前缀，返回 "nodeSeq:varName" 格式
                result.put(key.substring(prefix.length()), value);
            }
        });

        return result;
    }

    /**
     * 清理指定流程的所有变量
     *
     * 当流程执行完成后，清理该流程产生的所有变量缓存。
     *
     * @param flowId 流程ID
     */
    public void clearFlow(String flowId) {
        String prefix = flowId + FlowConstants.VARIABLE_REFERENCE_SEPARATOR;
        variables.keySet().removeIf(key -> key.startsWith(prefix));
    }

    /**
     * 清空所有变量缓存
     *
     * 通常在测试或系统重置时使用。
     */
    public void clearAll() {
        variables.clear();
    }

    /**
     * 获取指定节点的变量
     *
     * 返回指定流程中指定节点的所有输出变量。
     *
     * 【返回值示例】
     * {
     *   "temperature": 25.5,
     *   "humidity": 60
     * }
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @return 节点变量映射表，如果节点不存在返回空Map
     */
    public Map<String, Object> getNodeVariables(String flowId, Integer nodeSeq) {
        if (nodeSeq == null) {
            return new ConcurrentHashMap<>();
        }

        // 构建前缀: flowId:nodeSeq:
        String prefix = flowId + FlowConstants.VARIABLE_REFERENCE_SEPARATOR + nodeSeq + FlowConstants.VARIABLE_REFERENCE_SEPARATOR;
        Map<String, Object> result = new ConcurrentHashMap<>();

        variables.forEach((key, value) -> {
            if (key.startsWith(prefix)) {
                // 去掉前缀，返回变量名
                result.put(key.substring(prefix.length()), value);
            }
        });

        return result;
    }
}
