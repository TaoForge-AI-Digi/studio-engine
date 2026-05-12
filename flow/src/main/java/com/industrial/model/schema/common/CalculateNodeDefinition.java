package com.industrial.model.schema.common;

import com.industrial.model.schema.AbstractFlowNodeDefinition;
import com.industrial.model.schema.FlowNodeDefinition.ConfigProperty;
import com.industrial.model.schema.FlowNodeDefinition.PortDefinition;

import java.util.List;
import java.util.Map;

/**
 * 计算节点定义
 */
public class CalculateNodeDefinition extends AbstractFlowNodeDefinition {

    @Override
    public String getDescription() {
        return "对变量进行加减乘除运算，支持精度控制";
    }

    @Override
    public Map<String, PortDefinition> getOutputPorts() {
        return Map.of(
                "output", new PortDefinition("output", "计算结果", false)
        );
    }

    @Override
    public List<ConfigProperty> getConfigProperties() {
        return List.of(
                new ConfigProperty("condition", "计算表达式", "expression", true, "", "例如: ${value1} + ${value2}"),
                new ConfigProperty("precision", "精度", "select", false, "-1", "-1:保持原精度,0:四舍五入到整数,2:保留2位小数,4:保留4位小数")
        );
    }

    @Override
    public Map<String, List<ConfigProperty>> getConfigPropertiesGrouped() {
        return Map.of(
                "计算配置", List.of(
                        new ConfigProperty("condition", "计算表达式", "expression", true, "", "例如: ${value1} + ${value2}"),
                        new ConfigProperty("precision", "精度", "select", false, "-1", "-1:保持原精度,0:四舍五入到整数,2:保留2位小数,4:保留4位小数")
                )
        );
    }
}
