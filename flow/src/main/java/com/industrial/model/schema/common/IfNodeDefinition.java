package com.industrial.model.schema.common;

import com.industrial.model.schema.AbstractFlowNodeDefinition;
import com.industrial.model.schema.FlowNodeDefinition.ConfigProperty;
import com.industrial.model.schema.FlowNodeDefinition.PortDefinition;

import java.util.List;
import java.util.Map;

/**
 * 条件分支节点定义
 */
public class IfNodeDefinition extends AbstractFlowNodeDefinition {

    @Override
    public String getDescription() {
        return "根据条件表达式的结果，决定流程的走向";
    }

    @Override
    public Map<String, PortDefinition> getOutputPorts() {
        return Map.of(
                "true", new PortDefinition("true", "条件为真", false),
                "false", new PortDefinition("false", "条件为假", false)
        );
    }

    @Override
    public List<ConfigProperty> getConfigProperties() {
        return List.of(
                new ConfigProperty("condition", "条件表达式", "expression", true, "", "例如: ${value} > 10")
        );
    }

    @Override
    public Map<String, List<ConfigProperty>> getConfigPropertiesGrouped() {
        return Map.of(
                "条件配置", List.of(
                        new ConfigProperty("condition", "条件表达式", "expression", true, "", "例如: ${value} > 10")
                )
        );
    }
}
