package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * 变量定义模型
 * 用于定义流程节点输出的变量类型
 */
@Data
public class VariableDefinition {

    /**
     * 变量类型
     * 可选值: string, number, boolean, object, array
     */
    @JSONField(name = "type")
    private String type;

    /**
     * 默认值（可选）
     */
    @JSONField(name = "default")
    private Object defaultValue;

    /**
     * 描述（可选）
     */
    @JSONField(name = "description")
    private String description;

    /**
     * 是否设置了默认值
     */
    @JSONField(serialize = false, deserialize = false)
    private boolean hasDefaultValue;

    /**
     * 简化格式构造函数
     * 支持 "test": 10 这样的简化为 "test": { "default": 10, "type": "number" }
     */
    public static VariableDefinition fromValue(Object value) {
        VariableDefinition def = new VariableDefinition();

        if (value == null) {
            return def;
        }

        if (value instanceof VariableDefinition) {
            return (VariableDefinition) value;
        }

        if (value instanceof Number) {
            def.setType("number");
            def.setDefaultValue(((Number) value).doubleValue());
            def.setHasDefaultValue(true);
        } else if (value instanceof String) {
            def.setType("string");
            def.setDefaultValue(value);
            def.setHasDefaultValue(true);
        } else if (value instanceof Boolean) {
            def.setType("boolean");
            def.setDefaultValue(value);
            def.setHasDefaultValue(true);
        } else if (value instanceof java.util.Map) {
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> map = (java.util.Map<String, Object>) value;
            if (map.containsKey("type")) {
                def.setType(String.valueOf(map.get("type")));
            }
            if (map.containsKey("default")) {
                def.setDefaultValue(map.get("default"));
                def.setHasDefaultValue(true);
            }
            if (map.containsKey("description")) {
                def.setDescription(String.valueOf(map.get("description")));
            }
        }

        return def;
    }
}
