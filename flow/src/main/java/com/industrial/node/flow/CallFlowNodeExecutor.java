package com.industrial.node.flow;

import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.config.FlowEngineConfig;
import com.industrial.constant.FlowConstants;
import com.industrial.constant.FlowErrorMessages;
import com.industrial.context.FlowExecutionContext;
import com.industrial.context.FlowVariableCache;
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
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@RequiredArgsConstructor
@NodeType(FlowConstants.NODE_TYPE_CALL_FLOW)
@NodeName("调用子流程节点")
@NodeCategory(tag = "flow_trigger", name = "流程触发", icon = "⚡")
public class CallFlowNodeExecutor implements FlowNodeExecutor {

    private final FlowScheduler flowScheduler;
    private final FlowService flowService;
    private final NotificationService notificationService;
    private final FlowEngineConfig config;

    private static final ExecutorService callbackExecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r);
        t.setName("subflow-callback-" + t.getId());
        t.setDaemon(true);
        return t;
    });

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
        int timeout = TypeConvertUtil.toInt(resolvedConfig.get("timeout"), 30);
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
        inputs.put("_callChain", context.getCallChain());

        log.info("同步调用子流程开始: executionId={}, flowId={}, targetFlowId={}, targetFlowName={}, timeout={}s, retryCount={}, retryInterval={}s",
                context.getExecutionId(), context.getFlowId(), targetFlowId, targetFlowName, timeout, retryCount, retryInterval);

        FlowExecutionContext subContext = executeWithRetry(projectId, targetFlowId, targetFlowName, inputs, timeout, retryCount, retryInterval, context.getCallChain(), context);

        if (subContext.isFailed()) {
            String errorMsg = FlowErrorMessages.SUBFLOW_EXECUTION_FAILED + subContext.getErrorMessage();
            log.error("子流程执行失败: targetFlowId={}, targetFlowName={}, error={}", targetFlowId, targetFlowName, errorMsg);
            if (enableErrorNotification) {
                sendErrorNotification(context, currentNode, targetFlowId, targetFlowName, errorMsg);
            }
            throw new IllegalStateException(errorMsg);
        }

        Map<String, Object> outputs = collectOutputs(context, currentNode, subContext, targetFlowId);
        context.putNodeOutputs(currentNode.getSeq(), outputs);
        log.info("同步调用子流程完成: duration={}ms, targetFlowName={}", subContext.getDuration(), targetFlowName);
    }

    private FlowExecutionContext executeWithRetry(String projectId, String targetFlowId, String targetFlowName,
                                               Map<String, Object> inputs, int timeout, int retryCount, int retryInterval,
                                               java.util.List<String> callChain,
                                               FlowExecutionContext parentContext) throws Exception {
        AtomicInteger attemptNumber = new AtomicInteger(1);
        Exception lastException = null;

        while (attemptNumber.get() <= retryCount + 1) {
            try {
                FlowExecutionContext subContext = flowScheduler.scheduleSync(projectId, targetFlowId, inputs, callChain, parentContext);
                waitForCompletionWithLatch(subContext, targetFlowId, timeout);
                return subContext;
            } catch (Exception e) {
                lastException = e;
                if (attemptNumber.get() <= retryCount) {
                    log.warn("子流程执行失败，将进行第{}次重试: targetFlowName={}, attempt={}/{}, error={}",
                            attemptNumber.get(), targetFlowName, attemptNumber.get(), retryCount + 1, e.getMessage());
                    Thread.sleep(retryInterval * 1000L);
                } else {
                    log.error("子流程执行失败，已达到最大重试次数: targetFlowName={}, totalAttempts={}, error={}",
                            targetFlowName, attemptNumber.get(), e.getMessage());
                }
                attemptNumber.incrementAndGet();
            }
        }
        throw lastException;
    }

    private void waitForCompletionWithLatch(FlowExecutionContext subContext, String targetFlowId, int timeoutSeconds) throws Exception {
        CountDownLatch completionLatch = new CountDownLatch(1);
        long timeoutMs = timeoutSeconds * 1000L;
        long pollInterval = config.getSubflowPollIntervalMs();

        callbackExecutor.submit(() -> {
            try {
                while (subContext.isRunning()) {
                    Thread.sleep(pollInterval);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                completionLatch.countDown();
            }
        });

        boolean completed = completionLatch.await(timeoutMs, TimeUnit.MILLISECONDS);
        if (!completed) {
            throw new IllegalStateException(
                FlowErrorMessages.SUBFLOW_EXECUTION_TIMEOUT + targetFlowId + " (timeout: " + timeoutSeconds + "s)");
        }
    }

    protected void sendErrorNotification(FlowExecutionContext context, FlowNode currentNode,
                                     String targetFlowId, String targetFlowName, String errorMessage) {
        try {
            Map<String, Object> notificationData = Map.of(
                "executionId", context.getExecutionId(),
                "flowId", context.getFlowId(),
                "nodeSeq", String.valueOf(currentNode.getSeq()),
                "nodeName", currentNode.getName(),
                "targetFlowId", targetFlowId,
                "targetFlowName", targetFlowName,
                "errorMessage", errorMessage,
                "timestamp", System.currentTimeMillis()
            );

            notificationService.sendErrorNotification(context.getProjectId(), notificationData);
            log.info("错误通知已发送: targetFlowName={}", targetFlowName);
        } catch (Exception e) {
            log.warn("发送错误通知失败: targetFlowName={}, error={}", targetFlowName, e.getMessage());
        }
    }

    private Map<String, Object> collectOutputs(FlowExecutionContext context, FlowNode currentNode,
                                             FlowExecutionContext subContext, String targetFlowId) {
        Map<String, Object> outputs = new HashMap<>();
        Map<String, VariableDefinition> outputDefs = currentNode.getOutputs();
        FlowVariableCache mainVarCache = context.getVariableCache();
        Map<String, Object> mainVars = mainVarCache.getVariables();
        FlowVariableCache subVarCache = subContext.getVariableCache();

        for (Map.Entry<String, Object> entry : subVarCache.getFlowVariables(targetFlowId).entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            mainVars.put(targetFlowId + ":" + key, value);

            if (outputDefs != null && outputDefs.containsKey(extractVarName(key))) {
                outputs.put(extractVarName(key), value);
            }
        }

        if (outputDefs != null) {
            for (Map.Entry<String, VariableDefinition> entry : outputDefs.entrySet()) {
                String varName = entry.getKey();
                if (!outputs.containsKey(varName) && entry.getValue().isHasDefaultValue()) {
                    outputs.put(varName, entry.getValue().getDefaultValue());
                }
            }
        }
        return outputs;
    }

    private String extractVarName(String key) {
        int idx = key.lastIndexOf(':');
        return idx > 0 ? key.substring(idx + 1) : key;
    }
}
