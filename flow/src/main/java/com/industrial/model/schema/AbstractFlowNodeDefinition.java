package com.industrial.model.schema;

import com.industrial.annotation.MaxOutputVariables;
import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;

import java.util.List;
import java.util.Map;

/**
 * 流程节点定义抽象基类
 * 提供节点定义的通用实现
 */
public abstract class AbstractFlowNodeDefinition implements FlowNodeDefinition {

    @Override
    public String getNodeType() {
        NodeType annotation = getClass().getAnnotation(NodeType.class);
        return annotation != null ? annotation.value() : null;
    }

    @Override
    public String getNodeName() {
        NodeName annotation = getClass().getAnnotation(NodeName.class);
        return annotation != null ? annotation.value() : getClass().getSimpleName().replace("NodeDefinition", "");
    }

    @Override
    public String getCategoryTag() {
        NodeCategory annotation = getClass().getAnnotation(NodeCategory.class);
        return annotation != null ? annotation.tag() : "common";
    }

    @Override
    public String getCategoryName() {
        NodeCategory annotation = getClass().getAnnotation(NodeCategory.class);
        return annotation != null ? annotation.name() : "通用";
    }

    @Override
    public String getCategoryIcon() {
        NodeCategory annotation = getClass().getAnnotation(NodeCategory.class);
        return annotation != null ? annotation.icon() : "";
    }

    @Override
    public Map<String, PortDefinition> getInputPorts() {
        return Map.of("input", new PortDefinition("input", "输入", true));
    }

    @Override
    public Map<String, PortDefinition> getOutputPorts() {
        return Map.of("output", new PortDefinition("output", "输出", false));
    }

    @Override
    public int getMaxOutputVariables() {
        MaxOutputVariables annotation = getClass().getAnnotation(MaxOutputVariables.class);
        return annotation != null ? annotation.value() : 0;
    }
}
