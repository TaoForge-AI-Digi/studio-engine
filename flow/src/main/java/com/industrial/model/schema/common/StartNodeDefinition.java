package com.industrial.model.schema.common;

import com.industrial.model.schema.AbstractFlowNodeDefinition;
import com.industrial.model.schema.FlowNodeDefinition.PortDefinition;

import java.util.Map;

/**
 * 开始节点定义
 */
public class StartNodeDefinition extends AbstractFlowNodeDefinition {

    @Override
    public String getDescription() {
        return "流程的开始入口节点，每个流程必须以开始节点开头";
    }

    @Override
    public Map<String, PortDefinition> getOutputPorts() {
        return Map.of(
                "output", new PortDefinition("output", "输出", false)
        );
    }
}
