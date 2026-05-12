package com.industrial.node.flow;

import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.constant.FlowConstants;
import com.industrial.constant.FlowErrorMessages;
import com.industrial.context.FlowExecutionContext;
import com.industrial.model.FlowNode;
import com.industrial.model.VariableDefinition;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.scheduler.FlowScheduler;
import com.industrial.service.FlowService;
import com.industrial.service.NotificationService;
import com.industrial.util.TypeConvertUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@RequiredArgsConstructor
@NodeType(FlowConstants.NODE_TYPE_TRIGGER_FLOW)
@NodeName("触发异步流程节点")
@NodeCategory(tag = "flow_trigger", name = "流程触发", icon = "⚡")
public class TriggerFlowNodeExecutor implements FlowNodeExecutor {

    private final FlowScheduler flowScheduler;
    private final FlowService flowService;
    private final NotificationService notificationService;

    @Override
    public void validateConfig(Map<String, Object> config) {
        if (config == null) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_NULL);
        }
        String flowId = TypeConvertUtil.toString(config.get("targetFlowId"));
        if (flowId.isBlank()) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_MISSING_FLOW_ID);
        }
    }

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        FlowNode currentNode = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (currentNode == null) {
            throw new IllegalStateException(FlowErrorMessages.NODE_NOT_EXISTS);
        }

        Map<String, Object> resolvedConfig = context.resolveConfig(currentNode.getConfig());
        String targetFlowId = TypeConvertUtil.toString(resolvedConfig.get("targetFlowId"));
        String targetFlowName = TypeConvertUtil.toString(resolvedConfig.get("targetFlowName"));
        int retryCount = TypeConvertUtil.toInt(resolvedConfig.get("retryCount"), 0);
        int retryInterval = TypeConvertUtil.toInt(resolvedConfig.get("retryInterval"), 5);
        boolean enableErrorNotification = TypeConvertUtil.toBoolean(resolvedConfig.get("enableErrorNotification"), false);
        String projectId = context.getProjectId();

        flowService.validateCallChain(targetFlowId, context.getCallChain());

        if (context.isCallChainTooDeep()) {
            throw new IllegalStateException(FlowErrorMessages.CALL_CHAIN_TOO_DEEP + context.getCallChain().size());
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> inputs = TypeConvertUtil.cast(resolvedConfig.get("inputs"));
        if (inputs == null) {
            inputs = new HashMap<>();
        }
        inputs.put("_parentExecutionId", context.getExecutionId());
        inputs.put("_parentFlowId", context.getFlowId());
        inputs.put("_triggerNodeSeq", currentNode.getSeq());
        inputs.put("_callChain", context.getCallChain());

        log.info("异步触发子流程开始: executionId={}, flowId={}, targetFlowId={}, targetFlowName={}, retryCount={}, retryInterval={}s",
                context.getExecutionId(), context.getFlowId(), targetFlowId, targetFlowName, retryCount, retryInterval);

        FlowExecutionContext subContext = triggerWithRetry(projectId, targetFlowId, targetFlowName, inputs,
                retryCount, retryInterval, enableErrorNotification, context, currentNode, context.getCallChain());

        Map<String, Object> outputs = collectDefaultOutputs(currentNode);
        context.putNodeOutputs(currentNode.getSeq(), outputs);
        log.info("异步触发完成: triggeredExecutionId={}, targetFlowName={}", subContext.getExecutionId(), targetFlowName);
    }

    private Map<String, Object> collectDefaultOutputs(FlowNode currentNode) {
        Map<String, Object> outputs = new HashMap<>();
        Map<String, VariableDefinition> outputDefs = currentNode.getOutputs();

        if (outputDefs != null) {
            for (Map.Entry<String, VariableDefinition> entry : outputDefs.entrySet()) {
                if (entry.getValue().isHasDefaultValue()) {
                    outputs.put(entry.getKey(), entry.getValue().getDefaultValue());
                }
            }
        }
        return outputs;
    }

    private FlowExecutionContext triggerWithRetry(String projectId, String targetFlowId, String targetFlowName,
                                               Map<String, Object> inputs, int retryCount,
                                               int retryInterval, boolean enableErrorNotification,
                                               FlowExecutionContext context, FlowNode currentNode,
                                               java.util.List<String> callChain) throws Exception {
        AtomicInteger attemptNumber = new AtomicInteger(1);
        Exception lastException = null;

        while (attemptNumber.get() <= retryCount + 1) {
            try {
                return flowScheduler.scheduleAsync(projectId, targetFlowId, inputs, callChain);
            } catch (Exception e) {
                lastException = e;
                if (attemptNumber.get() <= retryCount) {
                    log.warn("异步触发子流程失败，将进行第{}次重试: targetFlowName={}, attempt={}/{}, error={}",
                            attemptNumber.get(), targetFlowName, attemptNumber.get(), retryCount + 1, e.getMessage());
                    Thread.sleep(retryInterval * 1000L);
                } else {
                    log.error("异步触发子流程失败，已达到最大重试次数: targetFlowName={}, totalAttempts={}, error={}",
                            targetFlowName, attemptNumber.get(), e.getMessage());
                }
                attemptNumber.incrementAndGet();
            }
        }

        String errorMsg = FlowErrorMessages.SUBFLOW_EXECUTION_FAILED + lastException.getMessage();
        log.error("异步触发子流程最终失败: targetFlowId={}, targetFlowName={}, error={}", targetFlowId, targetFlowName, errorMsg);

        if (enableErrorNotification) {
            sendErrorNotification(context, currentNode, targetFlowId, targetFlowName, errorMsg);
        }
        throw lastException;
    }

    private void sendErrorNotification(FlowExecutionContext context, FlowNode currentNode,
                                     String targetFlowId, String targetFlowName, String errorMessage) {
        try {
            Map<String, Object> notificationData = new HashMap<>();
            notificationData.put("executionId", context.getExecutionId());
            notificationData.put("flowId", context.getFlowId());
            notificationData.put("nodeSeq", currentNode.getSeq());
            notificationData.put("nodeName", currentNode.getName());
            notificationData.put("targetFlowId", targetFlowId);
            notificationData.put("targetFlowName", targetFlowName);
            notificationData.put("errorMessage", errorMessage);
            notificationData.put("timestamp", System.currentTimeMillis());

            notificationService.sendErrorNotification(context.getProjectId(), notificationData);
            log.info("错误通知已发送: targetFlowName={}", targetFlowName);
        } catch (Exception e) {
            log.warn("发送错误通知失败: targetFlowName={}, error={}", targetFlowName, e.getMessage());
        }
    }
}
