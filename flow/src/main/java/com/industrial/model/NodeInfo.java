package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ============================================================
 * 节点简要信息DTO (Node Info DTO)
 * ============================================================
 *
 * 【职责说明】
 * NodeInfo 是节点简要信息的数据传输对象，
 * 用于返回节点的基本信息，常用于列表展示。
 *
 * 【字段说明】
 *
 * | 字段 | 类型 | 说明 |
 * |------|------|------|
 * | seq | Integer | 节点顺序号，唯一标识 |
 * | nodeId | String | 节点类型标识（如 start, end, if） |
 * | name | String | 节点显示名称 |
 *
 * 【JSON 示例】
 *
 * ```json
 * {
 *   "seq": 1,
 *   "nodeId": "start",
 *   "name": "开始"
 * }
 * ```
 *
 * 【使用场景】
 *
 * 1. 流程节点列表
 *    - 显示流程中的所有节点
 *    - 按顺序号排序
 *
 * 2. 节点快速预览
 *    - 不需要完整节点信息时使用
 *    - 减少数据传输量
 *
 * 3. 节点选择器
 *    - 选择要操作的节点
 *    - 显示节点基本属性
 *
 * 【与 FlowNode 的区别】
 *
 * | 属性 | FlowNode | NodeInfo |
 * |------|----------|----------|
 * | 复杂度 | 完整节点信息 | 简化信息 |
 * | 用途 | 流程执行 | 数据传输 |
 * | 包含配置 | 是 | 否 |
 * | 包含连接 | 是 | 否 |
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NodeInfo {

    /**
     * 节点顺序号
     */
    @JSONField(name = "seq")
    private Integer seq;

    /**
     * 节点ID（节点类型标识，如 start, end, if 等）
     */
    @JSONField(name = "nodeId")
    private String nodeId;

    /**
     * 节点名称（显示名称）
     */
    @JSONField(name = "name")
    private String name;
}
