package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.List;

/**
 * ============================================================
 * 流程定义模型 (Flow Definition Model)
 * ============================================================
 *
 * 【职责说明】
 * FlowDefinition 是流程定义的数据模型，
 * 表示一个完整的流程定义，包含流程元信息和节点列表。
 *
 * 【数据结构】
 *
 *  1. 元信息
 *     - id: 流程唯一标识
 *     - name: 流程名称
 *     - description: 流程描述
 *     - version: 流程版本
 *     - enabled: 是否启用
 *
 *  2. 时间信息
 *     - createTime: 创建时间戳
 *     - updateTime: 更新时间戳
 *
 *  3. 节点列表
 *     - nodes: 流程节点列表
 *     - 定义流程的执行逻辑
 *
 * 【流程执行原理】
 *
 * 流程由一系列节点组成，节点之间通过 connection 建立连接关系：
 *
 *  [Start] -> [节点1] -> [节点2] -> [End]
 *                |
 *                v
 *            [If节点]
 *            /      \
 *         true      false
 *           |        |
 *           v        v
 *       [节点A]  [节点B]
 *
 * 【节点顺序执行】
 *
 * 节点按 seq 顺序执行，但实际执行顺序由 connection 决定：
 * - 正常节点：执行完当前节点后，查找 connection.normal
 * - If节点：根据条件结果查找 connection.true 或 connection.false
 * - 到达 End 节点时流程结束
 *
 * 【使用示例】
 *
 * ```java
 * // 从JSON加载流程定义
 * FlowDefinition flow = loadFlowDefinition("flow.json");
 *
 * // 根据seq查找节点
 * FlowNode startNode = flow.findNodeBySeq(1);
 *
 * // 遍历所有节点
 * for (FlowNode node : flow.getNodes()) {
 *     System.out.println(node.getSeq() + ": " + node.getType());
 * }
 * ```
 *
 * 【持久化】
 *
 * 流程定义通常以 JSON 格式存储：
 *
 * ```json
 * {
 *   "id": "flow_001",
 *   "name": "数据采集流程",
 *   "description": "定时采集传感器数据",
 *   "nodes": [...],
 *   "version": "1.0",
 *   "enabled": true,
 *   "createTime": 1640000000000,
 *   "updateTime": 1640000000000
 * }
 * ```
 *
 * 【与 FlowNode 的关系】
 *
 * 一个 FlowDefinition 包含多个 FlowNode：
 * - FlowDefinition 是容器
 * - FlowNode 是容器内的节点
 * - 节点之间通过 connection 关联
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
public class FlowDefinition {

    /**
     * 流程ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 流程名称
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 流程描述
     */
    @JSONField(name = "description")
    private String description;

    /**
     * 流程节点列表
     */
    @JSONField(name = "nodes")
    private List<FlowNode> nodes;

    /**
     * 流程版本（可选）
     */
    @JSONField(name = "version")
    private String version;

    /**
     * 流程创建时间（可选）
     */
    @JSONField(name = "createTime")
    private Long createTime;

    /**
     * 流程更新时间（可选）
     */
    @JSONField(name = "updateTime")
    private Long updateTime;

    /**
     * 是否启用（流程级别）
     */
    @JSONField(name = "enabled")
    private boolean enabled = true;

    /**
     * 根据seq查找节点
     * @param seq 节点顺序号
     * @return 找到的节点，未找到返回null
     */
    public FlowNode findNodeBySeq(Integer seq) {
        if (nodes == null || seq == null) {
            return null;
        }
        return nodes.stream()
                .filter(node -> node.getSeq().equals(seq))
                .findFirst()
                .orElse(null);
    }
}
