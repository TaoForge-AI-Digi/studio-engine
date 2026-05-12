package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;

import com.industrial.model.schema.NodeSchema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ============================================================
 * 流程节点模型 (Flow Node Model)
 * ============================================================
 *
 * 【职责说明】
 * FlowNode 是流程引擎中的核心节点数据模型，
 * 继承自 NodeSchema 基类，表示流程图中的一个节点。
 *
 * 【节点组成】
 *
 * 1. 基础信息
 *    - seq: 节点顺序号，唯一标识
 *    - type: 节点类型（定义节点行为）
 *    - name: 节点名称
 *    - config: 节点配置参数
 *
 * 2. 位置信息
 *    - x: X坐标（用于前端渲染）
 *    - y: Y坐标（用于前端渲染）
 *
 * 3. 输入输出
 *    - inputs: 输入变量定义
 *    - outputs: 输出变量定义
 *
 * 4. 连接信息
 *    - connection: 输出连接映射
 *    - 定义节点的后续节点关系
 *
 * 【节点类型分类】
 *
 * | 类别 | 节点类型 | 说明 |
 * |------|----------|------|
 * | 通用 | start | 开始节点 |
 * | 通用 | end | 结束节点 |
 * | 通用 | delay | 延时节点 |
 * | 通用 | calculate | 计算节点 |
 * | 通用 | variables_update | 变量更新节点 |
 * | 设备 | modbus_read | Modbus读取 |
 * | 设备 | modbus_write | Modbus写入 |
 * | 设备 | tcp_read | TCP读取 |
 * | 设备 | tcp_write | TCP写入 |
 * | 设备 | ttl_read | TTL读取 |
 * | 设备 | ttl_write | TTL写入 |
 * | 流程 | trigger_flow | 触发流程 |
 * | 流程 | call_flow | 调用流程 |
 * | 控制 | if | 条件分支 |
 *
 * 【连接格式说明】
 *
 * connection 定义节点的输出连接到哪些目标节点：
 *
 * ```json
 * {
 *   "normal": 2,           // 正常出口连接到节点2
 *   "true": 3,            // 条件为true时连接到节点3
 *   "false": 4            // 条件为false时连接到节点4
 * }
 * ```
 *
 * 连接值可以是单个节点seq或节点seq数组。
 *
 * 【使用示例】
 *
 * ```java
 * // 获取节点的下一个节点
 * FlowNode node = flow.findNodeBySeq(1);
 * Integer nextNode = node.getNextNode("normal");
 *
 * // 获取条件分支的下一节点
 * Integer trueNode = node.getNextNode("true");
 * Integer falseNode = node.getNextNode("false");
 * ```
 *
 * 【与 NodeSchema 的关系】
 *
 * FlowNode 继承 NodeSchema，扩展了流程引擎特有的属性：
 * - 添加了 seq（顺序号）
 * - 添加了 x, y（位置坐标）
 * - 添加了 connection（连接信息）
 * - 重写了 getOutputs() 方法以支持缓存
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FlowNode extends NodeSchema {

    /**
     * 节点顺序号
     */
    @JSONField(name = "seq")
    private Integer seq;

    /**
     * X 坐标（用于前端渲染）
     */
    @JSONField(name = "x")
    private Double x;

    /**
     * Y 坐标（用于前端渲染）
     */
    @JSONField(name = "y")
    private Double y;

    /**
     * 连接信息（定义节点的输出连接）
     * key: 端口名 (normal, true, false)
     * value: 目标节点seq或seq列表
     */
    @JSONField(name = "connection")
    private Map<String, Object> connection;

    /**
     * 获取转换后的输出定义（兼容旧格式）
     */
    @JSONField(serialize = false, deserialize = false)
    private transient Map<String, VariableDefinition> outputsCache;

    /**
     * 获取输出定义
     * 自动处理简化格式和标准格式
     */
    @Override
    public Map<String, VariableDefinition> getOutputs() {
        if (outputsCache != null) {
            return outputsCache;
        }

        outputsCache = new HashMap<>();
        Object outputsObj = super.getOutputs();

        if (outputsObj instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> outputsMap = (Map<String, Object>) outputsObj;
            outputsMap.forEach((key, value) -> {
                outputsCache.put(key, VariableDefinition.fromValue(value));
            });
        }

        return outputsCache;
    }

    /**
     * 设置输出定义
     */
    @Override
    public void setOutputs(Object outputs) {
        super.setOutputs(outputs);
        this.outputsCache = null; // 清除缓存
    }

    /**
     * 获取下一个节点列表
     */
    public List<Integer> getNextNodes(String port) {
        if (connection == null || !connection.containsKey(port)) {
            return List.of();
        }
        Object value = connection.get(port);
        if (value instanceof Integer) {
            return List.of((Integer) value);
        } else if (value instanceof List) {
            @SuppressWarnings("unchecked")
            List<Integer> list = (List<Integer>) value;
            return list;
        }
        return List.of();
    }

    /**
     * 获取下一个节点（单连接）
     */
    public Integer getNextNode(String port) {
        List<Integer> nextNodes = getNextNodes(port);
        return nextNodes.isEmpty() ? null : nextNodes.get(0);
    }

    /**
     * 检查是否有连接
     */
    public boolean hasConnection() {
        return connection != null && !connection.isEmpty();
    }

    /**
     * 获取连接的目标端口数
     */
    public int getConnectionCount() {
        return connection != null ? connection.size() : 0;
    }
}
