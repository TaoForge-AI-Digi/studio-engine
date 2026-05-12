package com.industrial.model.schema.common;

import com.industrial.model.schema.AbstractFlowNodeDefinition;
import com.industrial.model.schema.FlowNodeDefinition.PortDefinition;

import java.util.Map;

/**
 * 结束节点定义
 */
public class EndNodeDefinition extends AbstractFlowNodeDefinition {

    @Override
    public String getDescription() {
        return "流程的结束节点，表示流程执行完毕";
    }

    @Override
    public Map<String, PortDefinition> getInputPorts() {
        return Map.of(
                "input", new PortDefinition("input", "输入", true)
        );
    }

    @Override
    public Map<String, PortDefinition> getOutputPorts() {
        return Map.of();
    }
}
