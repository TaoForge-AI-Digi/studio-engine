package com.industrial.model.schema.flow;

import com.industrial.model.schema.AbstractFlowNodeDefinition;
import com.industrial.model.schema.FlowNodeDefinition.ConfigProperty;
import com.industrial.model.schema.FlowNodeDefinition.PortDefinition;

import java.util.List;
import java.util.Map;

/**
 * 调用子流程节点定义
 */
public class CallFlowNodeDefinition extends AbstractFlowNodeDefinition {

    @Override
    public String getDescription() {
        return "同步调用子流程，等待子流程执行完成后继续";
    }

    @Override
    public Map<String, PortDefinition> getOutputPorts() {
        return Map.of(
                "output", new PortDefinition("output", "输出", false)
        );
    }

    @Override
    public List<ConfigProperty> getConfigProperties() {
        return List.of(
                new ConfigProperty("flow", "目标流程", "flow_selector", true, "", "选择要调用的子流程"),
                new ConfigProperty("inputs", "输入参数", "kv", false, "{}", "传递给子流程的输入参数")
        );
    }

    @Override
    public Map<String, List<ConfigProperty>> getConfigPropertiesGrouped() {
        return Map.of(
                "流程配置", List.of(
                        new ConfigProperty("flow", "目标流程", "flow_selector", true, "", "选择要调用的子流程")
                ),
                "参数配置", List.of(
                        new ConfigProperty("inputs", "输入参数", "kv", false, "{}", "传递给子流程的输入参数")
                )
        );
    }
}
