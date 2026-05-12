package com.industrial.node.common;

import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.constant.FlowConstants;
import com.industrial.constant.FlowErrorMessages;
import com.industrial.context.FlowExecutionContext;
import com.industrial.model.FlowNode;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.util.ExpressionEvaluator;
import com.industrial.util.TypeConvertUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_IF)
@NodeName("条件分支节点")
@NodeCategory(tag = "common", name = "通用", icon = "")
public class IfNodeExecutor implements FlowNodeExecutor {

    @Override
    public void validateConfig(Map<String, Object> config) {
        if (config == null) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_NULL);
        }
        String condition = TypeConvertUtil.toString(config.get("condition"));
        if (condition.isBlank()) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_MISSING_CONDITION);
        }
    }

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        FlowNode currentNode = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (currentNode == null || currentNode.getConfig() == null) {
            throw new IllegalStateException(FlowErrorMessages.NODE_CONFIG_NOT_EXISTS);
        }

        Map<String, Object> resolvedConfig = context.resolveConfig(currentNode.getConfig());
        String conditionExpr = TypeConvertUtil.toString(resolvedConfig.get("condition"), "");

        boolean result = ExpressionEvaluator.evaluate(conditionExpr, 
            ref -> context.resolveReference("${" + ref + "}"));

        context.setTag("lastConditionResult", result);
        log.info("条件判断: {} = {}", conditionExpr, result);
    }
}
