package com.industrial.node.common;

import com.industrial.annotation.MaxOutputVariables;
import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.constant.FlowConstants;
import com.industrial.constant.FlowErrorMessages;
import com.industrial.context.FlowExecutionContext;
import com.industrial.model.FlowNode;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.util.TypeConvertUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_MOCK_VALUE)
@NodeName("模拟值节点")
@NodeCategory(tag = "common", name = "通用", icon = "")
@MaxOutputVariables(1)
public class MockValueNodeExecutor implements FlowNodeExecutor {

    private final Random random = new Random();

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        FlowNode currentNode = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (currentNode == null) {
            throw new IllegalStateException(FlowErrorMessages.NODE_CONFIG_NOT_EXISTS);
        }

        Map<String, Object> config = context.resolveConfig(currentNode.getConfig());

        long delay = TypeConvertUtil.toLong(config.get("delay"), 0);
        if (delay > 0) {
            Thread.sleep(delay);
        }

        Map<String, Object> outputs = generateOutputs(currentNode, config);
        context.putNodeOutputs(currentNode.getSeq(), outputs);

        log.info("模拟值生成: flowId={}, nodeSeq={}, outputs={}",
                context.getFlowId(), currentNode.getSeq(), outputs);
    }

    private Map<String, Object> generateOutputs(FlowNode node, Map<String, Object> config) {
        Map<String, Object> outputs = new HashMap<>();

        double min = TypeConvertUtil.toDouble(config.get("min_value"), 0);
        double max = TypeConvertUtil.toDouble(config.get("max_value"), 100);

        if (node.getOutputs() != null && !node.getOutputs().isEmpty()) {
            for (String varName : node.getOutputs().keySet()) {
                outputs.put(varName, generateValue(varName, min, max));
            }
        } else {
            outputs.put("value", min + (max - min) * random.nextDouble());
        }

        return outputs;
    }

    private Object generateValue(String varName, double min, double max) {
        String lowerName = varName.toLowerCase();

        if (lowerName.contains("temp")) {
            double value = min + (max - min) * random.nextDouble();
            return Math.round(value * 10) / 10.0;
        }

        if (lowerName.contains("flag") || lowerName.contains("status")) {
            return random.nextBoolean();
        }

        if (min == 0 && max == 100) {
            return random.nextInt(101);
        }

        return min + (max - min) * random.nextDouble();
    }
}
