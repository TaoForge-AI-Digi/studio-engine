package com.industrial.model.schema;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.Map;

/**
 * 节点统一 Schema 基类
 * 所有节点类型都应继承此类，确保数据结构一致性
 */
@Data
public class NodeSchema {

    /**
     * 节点ID（节点类型标识，如 start, end, if, call_flow 等）
     */
    @JSONField(name = "nodeId")
    private String nodeId;

    /**
     * 节点名称（显示名称）
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 节点描述
     */
    @JSONField(name = "description")
    private String description;

    /**
     * 节点配置（具体节点类型的配置参数）
     */
    @JSONField(name = "config")
    private Map<String, Object> config;

    /**
     * 输入定义（可选，定义节点期望的输入变量）
     */
  /*  @JSONField(name = "inputs")
    private Map<String, Object> inputs;*/

    /**
     * 输出定义（定义节点产生的输出变量）
     */
    @JSONField(name = "outputs")
    private Object outputs;

    /**
     * 节点样式（用于前端渲染）
     */
   /* @JSONField(name = "style")
    private Map<String, Object> style;*/

    /**
     * 节点属性（扩展字段，可用于存储节点特定属性）
     */
    /*@JSONField(name = "properties")
    private Map<String, Object> properties;*/

    /**
     * 验证配置是否有效
     */
    @JSONField(serialize = false)
    public boolean isConfigValid() {
        return config != null && !config.isEmpty();
    }

    /**
     * 检查是否有输出定义
     */
    public boolean hasOutputs() {
        return outputs != null;
    }

    /**
     * 检查是否有输入定义
     */
    /*public boolean hasInputs() {
        return inputs != null && !inputs.isEmpty();
    }*/
}
