package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ============================================================
 * 节点输出变量DTO (Node Output Info DTO)
 * ============================================================
 *
 * 【职责说明】
 * NodeOutputInfo 是节点输出变量的数据传输对象，
 * 用于返回节点的输出变量信息给前端或外部系统。
 *
 * 【字段说明】
 *
 * | 字段 | 类型 | 说明 |
 * |------|------|------|
 * | name | String | 变量名称 |
 * | type | String | 变量数据类型 |
 * | description | String | 变量描述 |
 * | default | Object | 默认值 |
 *
 * 【数据类型选项】
 *
 * | 类型值 | 说明 |
 * |--------|------|
 * | string | 字符串类型 |
 * | number | 数字类型 |
 * | boolean | 布尔类型 |
 * | object | 对象类型 |
 * | array | 数组类型 |
 *
 * 【JSON 示例】
 *
 * ```json
 * {
 *   "name": "temperature",
 *   "type": "number",
 *   "description": "温度值",
 *   "default": 25.0
 * }
 * ```
 *
 * 【工厂方法】
 *
 * fromVariable(String name, VariableDefinition def)
 * - 从 VariableDefinition 构建 NodeOutputInfo
 * - 如果 def 为 null，返回默认值
 *
 * 【使用场景】
 *
 * 1. 节点定义查询
 *    - 获取节点支持的输出变量
 *    - 显示变量类型和默认值
 *
 * 2. 流程设计器
 *    - 显示节点的输出端口
 *    - 提示变量名称和类型
 *
 * 3. 变量映射
 *    - 连接节点时显示可用的输出变量
 *    - 帮助用户正确配置变量引用
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NodeOutputInfo {

    /**
     * 变量名称
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 变量类型
     */
    @JSONField(name = "type")
    private String type;

    /**
     * 变量描述
     */
    @JSONField(name = "description")
    private String description;

    /**
     * 默认值
     */
    @JSONField(name = "default")
    private Object defaultValue;

    /**
     * 从VariableDefinition构建
     */
    public static NodeOutputInfo fromVariable(String name, VariableDefinition def) {
        if (def == null) {
            return new NodeOutputInfo(name, "string", null, null);
        }
        return new NodeOutputInfo(
                name,
                def.getType() != null ? def.getType() : "string",
                def.getDescription(),
                def.getDefaultValue()
        );
    }
}
