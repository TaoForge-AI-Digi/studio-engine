package com.industrial.model.schema.common;

import com.industrial.model.schema.AbstractFlowNodeDefinition;
import com.industrial.model.schema.FlowNodeDefinition.ConfigProperty;
import com.industrial.model.schema.FlowNodeDefinition.VariableDefinition;

import java.util.List;
import java.util.Map;

/**
 * 模拟值节点定义
 */
public class MockValueNodeDefinition extends AbstractFlowNodeDefinition {

    @Override
    public String getDescription() {
        return "生成模拟数据值，用于测试和演示";
    }

    @Override
    public List<VariableDefinition> getOutputVariables() {
        return List.of(
                new VariableDefinition("value", "模拟值", "number", "生成的随机数值")
        );
    }

    @Override
    public List<ConfigProperty> getConfigProperties() {
        return List.of(
                new ConfigProperty("min_value", "最小值", "number", false, "0"),
                new ConfigProperty("max_value", "最大值", "number", false, "100"),
                new ConfigProperty("delay", "延迟(毫秒)", "number", false, "0", "生成前延迟时间")
        );
    }

    @Override
    public Map<String, List<ConfigProperty>> getConfigPropertiesGrouped() {
        return Map.of(
                "值配置", List.of(
                        new ConfigProperty("min_value", "最小值", "number", false, "0"),
                        new ConfigProperty("max_value", "最大值", "number", false, "100")
                ),
                "高级配置", List.of(
                        new ConfigProperty("delay", "延迟(毫秒)", "number", false, "0", "生成前延迟时间")
                )
        );
    }
}
