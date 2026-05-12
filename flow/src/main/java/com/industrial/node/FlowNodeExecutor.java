package com.industrial.node;

import com.industrial.annotation.MaxOutputVariables;
import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.context.FlowExecutionContext;

import java.util.Map;

public interface FlowNodeExecutor {

    default String getNodeType() {
        NodeType annotation = this.getClass().getAnnotation(NodeType.class);
        return annotation != null ? annotation.value() : null;
    }

    void execute(FlowExecutionContext context) throws Exception;

    default String getNodeName() {
        NodeName annotation = this.getClass().getAnnotation(NodeName.class);
        return annotation != null ? annotation.value() : this.getClass().getSimpleName();
    }

    default String getCategoryTag() {
        NodeCategory annotation = this.getClass().getAnnotation(NodeCategory.class);
        return annotation != null ? annotation.tag() : "common";
    }

    default String getCategoryName() {
        NodeCategory annotation = this.getClass().getAnnotation(NodeCategory.class);
        return annotation != null ? annotation.name() : "通用";
    }

    default String getCategoryIcon() {
        NodeCategory annotation = this.getClass().getAnnotation(NodeCategory.class);
        return annotation != null ? annotation.icon() : "";
    }

    default int getMaxOutputVariables() {
        MaxOutputVariables annotation = this.getClass().getAnnotation(MaxOutputVariables.class);
        return annotation != null ? annotation.value() : 0;
    }

    default void validateConfig(Map<String, Object> config) throws IllegalArgumentException {
    }
}
