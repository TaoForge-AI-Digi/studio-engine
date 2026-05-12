package com.industrial.context;

import com.industrial.constant.FlowConstants;
import com.industrial.model.FlowDefinition;
import com.industrial.model.FlowNode;
import com.industrial.model.VariableDefinition;
import com.industrial.util.TypeConvertUtil;
import com.industrial.util.VariableResolver;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Slf4j
@Getter
public class FlowExecutionContext {

    private static final Pattern VAR_REF_PATTERN = Pattern.compile("\\$\\{([^}]+)\\}");
    private static final Pattern INTEGER_PATTERN = Pattern.compile("-?\\d+$");
    private static final Pattern DECIMAL_PATTERN = Pattern.compile("-?\\d+\\.\\d+$");
    private static final int MAX_CALL_CHAIN_DEPTH = 100;

    private final String executionId;
    private final String projectId;
    private final String flowId;
    private final FlowDefinition flowDefinition;
    private final String triggerType;
    private final long startTime;
    private final List<String> callChain;

    private volatile String status = FlowConstants.STATUS_RUNNING;
    private volatile Object result;
    private volatile String errorMessage;
    private volatile Integer currentNodeSeq;
    private volatile String lastOutputPort = FlowConstants.CONNECTION_NORMAL;
    private Runnable completionCallback;

    private final FlowVariableCache variableCache;
    private final ExternalInputStore externalInput;
    private final NodeExecutionTracker nodeTracker;
    private final Map<String, Object> tags = new ConcurrentHashMap<>();

    private volatile FlowExecutionContext parentContext;

    public FlowExecutionContext(String projectId, String flowId,
                               FlowDefinition flowDefinition, String triggerType) {
        this.executionId = UUID.randomUUID().toString().replace("-", "");
        this.projectId = projectId;
        this.flowId = flowId;
        this.flowDefinition = flowDefinition;
        this.triggerType = triggerType;
        this.startTime = System.currentTimeMillis();
        this.callChain = new ArrayList<>();

        this.variableCache = new FlowVariableCache();
        this.externalInput = new ExternalInputStore();
        this.nodeTracker = new NodeExecutionTracker();

        if (flowDefinition != null && flowDefinition.getNodes() != null) {
            this.nodeTracker.initialize(flowDefinition.getNodes());
        }

        log.info("创建流程执行上下文: executionId={}, projectId={}, flowId={}, triggerType={}",
                executionId, projectId, flowId, triggerType);
    }

    public FlowExecutionContext(String projectId, String flowId,
                               FlowDefinition flowDefinition, String triggerType,
                               Map<String, Object> inputs) {
        this(projectId, flowId, flowDefinition, triggerType);
        if (inputs != null) {
            this.externalInput.putAll(inputs);
        }
    }

    public FlowExecutionContext(String projectId, String flowId,
                               FlowDefinition flowDefinition, String triggerType,
                               List<String> parentCallChain) {
        this(projectId, flowId, flowDefinition, triggerType);
        if (parentCallChain != null && !parentCallChain.isEmpty()) {
            this.callChain.addAll(parentCallChain);
        }
        this.callChain.add(flowId);

        log.info("创建带调用链的流程执行上下文: executionId={}, flowId={}, callChain={}",
                executionId, flowId, callChain);
    }

    public FlowExecutionContext(String projectId, String flowId,
                               FlowDefinition flowDefinition, String triggerType,
                               Map<String, Object> inputs,
                               List<String> parentCallChain) {
        this(projectId, flowId, flowDefinition, triggerType, parentCallChain);
        if (inputs != null) {
            this.externalInput.putAll(inputs);
        }
    }

    public boolean isInCallChain(String targetFlowId) {
        if (targetFlowId == null) {
            return false;
        }
        return callChain.contains(targetFlowId);
    }

    public void addToCallChain(String flowId) {
        if (flowId != null && !callChain.contains(flowId)) {
            callChain.add(flowId);
        }
    }

    public boolean isCallChainTooDeep() {
        return callChain.size() >= MAX_CALL_CHAIN_DEPTH;
    }

    public String getCallChainDescription() {
        return String.join(" → ", callChain);
    }

    public void setCurrentNode(Integer nodeSeq) {
        this.currentNodeSeq = nodeSeq;
    }

    public FlowNode findNodeBySeq(Integer nodeSeq) {
        if (nodeSeq == null) {
            return null;
        }
        return findNodeBySeq(this.flowId, nodeSeq);
    }

    public FlowNode getCurrentNode() {
        return findNodeBySeq(currentNodeSeq);
    }

    public FlowNode findNodeBySeq(String flowId, int nodeSeq) {
        if (flowDefinition == null || flowDefinition.getNodes() == null) {
            return null;
        }
        return flowDefinition.getNodes().stream()
                .filter(n -> n.getSeq() != null && n.getSeq() == nodeSeq)
                .findFirst()
                .orElse(null);
    }

    public void putNodeOutputs(Integer nodeSeq, Map<String, Object> outputs) {
        if (outputs != null && !outputs.isEmpty()) {
            variableCache.putAll(flowId, nodeSeq, outputs);
            log.debug("存储节点输出: flowId={}, nodeSeq={}, outputs={}", flowId, nodeSeq, outputs.keySet());
        }
    }

    public Object getNodeOutput(Integer nodeSeq, String varName) {
        return variableCache.get(flowId, nodeSeq, varName);
    }

    public Object getExternalInput(String varName) {
        return externalInput.get(varName);
    }

    public Object resolveReference(String reference) {
        if (reference == null || reference.isEmpty()) {
            return "";
        }
        String ref = extractRefContent(reference);
        if (ref.startsWith(FlowConstants.GLOBAL_VARIABLE_PREFIX)) {
            String variableId = ref.substring(FlowConstants.GLOBAL_VARIABLE_PREFIX.length());
            return resolveGlobalVariable(variableId);
        }
        return resolveNodeVariable(ref);
    }

    private String extractRefContent(String reference) {
        if (reference.startsWith("${") && reference.endsWith("}")) {
            return reference.substring(2, reference.length() - 1);
        }
        return reference;
    }

    private Object resolveNodeVariable(String ref) {
        String[] parts = ref.split(FlowConstants.VARIABLE_REFERENCE_SEPARATOR);
        if (parts.length < 3) {
            log.warn("无效的变量引用格式: {}", ref);
            return "";
        }

        String refFlowId = parts[0];
        int refNodeSeq = parseNodeSeq(parts[1], ref);
        String varName = extractVarName(parts);

        if (varName == null) {
            return "";
        }

        Object value = variableCache.get(refFlowId, refNodeSeq, varName);
        if (TypeConvertUtil.hasValue(value)) {
            return value;
        }

        value = getDefaultValue(refFlowId, refNodeSeq, varName);
        if (TypeConvertUtil.hasValue(value)) {
            return value;
        }

        // 尝试从父上下文中获取（支持跨流程变量引用）
        if (parentContext != null) {
            return parentContext.resolveNodeVariableFromAncestor(refFlowId, refNodeSeq, varName);
        }

        return "";
    }

    public Object resolveNodeVariableFromAncestor(String refFlowId, int refNodeSeq, String varName) {
        Object value = variableCache.get(refFlowId, refNodeSeq, varName);
        if (TypeConvertUtil.hasValue(value)) {
            return value;
        }

        // 尝试获取默认值
        FlowNode node = findNodeBySeq(refFlowId, refNodeSeq);
        if (node != null && node.getOutputs() != null) {
            VariableDefinition varDef = node.getOutputs().get(varName);
            if (varDef != null && varDef.isHasDefaultValue()) {
                return varDef.getDefaultValue();
            }
        }

        // 继续向父上下文查找
        if (parentContext != null) {
            return parentContext.resolveNodeVariableFromAncestor(refFlowId, refNodeSeq, varName);
        }

        return "";
    }

    public void setParentContext(FlowExecutionContext parentContext) {
        this.parentContext = parentContext;
    }

    public Object resolveNodeVariableFromAnyContext(String refFlowId, int refNodeSeq, String varName) {
        if (refFlowId == null || varName == null) {
            return "";
        }

        if (refFlowId.equals(this.flowId)) {
            return resolveNodeVariableFromAncestor(refFlowId, refNodeSeq, varName);
        }

        if (parentContext != null) {
            return parentContext.resolveNodeVariableFromAnyContext(refFlowId, refNodeSeq, varName);
        }

        return "";
    }

    private int parseNodeSeq(String seqStr, String reference) {
        try {
            return Integer.parseInt(seqStr);
        } catch (NumberFormatException e) {
            log.warn("变量引用中的节点顺序号格式错误: {}", reference);
            return 0;
        }
    }

    private String extractVarName(String[] parts) {
        if (parts.length <= 2) {
            return null;
        }
        if (parts.length == 3) {
            return parts[2];
        }
        StringBuilder varName = new StringBuilder(parts[2]);
        for (int i = 3; i < parts.length; i++) {
            varName.append(":").append(parts[i]);
        }
        return varName.toString();
    }

    private Object resolveGlobalVariable(String variableId) {
        return VariableResolver.resolveGlobalVariable(projectId, variableId);
    }

    private Object getDefaultValue(String flowId, int nodeSeq, String varName) {
        FlowNode node = findNodeBySeq(flowId, nodeSeq);
        if (node == null || node.getOutputs() == null) {
            return null;
        }
        VariableDefinition varDef = node.getOutputs().get(varName);
        if (varDef != null && varDef.isHasDefaultValue()) {
            return varDef.getDefaultValue();
        }
        return null;
    }

    public Map<String, Object> resolveConfig(Map<String, Object> config) {
        if (config == null || config.isEmpty()) {
            return config;
        }
        Map<String, Object> resolved = new ConcurrentHashMap<>();
        for (Map.Entry<String, Object> entry : config.entrySet()) {
            Object value = entry.getValue();
            Object resolvedValue = resolveConfigValue(value);
            resolved.put(entry.getKey(), resolvedValue);
        }
        return resolved;
    }

    private Object resolveConfigValue(Object value) {
        if (value instanceof String) {
            return resolveStringReferences((String) value);
        } else if (value instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> nestedMap = (Map<String, Object>) value;
            return resolveConfig(nestedMap);
        } else if (value instanceof java.util.List) {
            return resolveListReferences((java.util.List<?>) value);
        }
        return value;
    }

    private Object resolveStringReferences(String value) {
        if (value == null || !value.contains("${")) {
            return value;
        }
        java.util.regex.Matcher matcher = VAR_REF_PATTERN.matcher(value);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String ref = matcher.group(1);
            Object resolvedValue = resolveReference("${" + ref + "}");
            String replacement = "null".equals(String.valueOf(resolvedValue)) ? "" : String.valueOf(resolvedValue);
            matcher.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return parseNumericValue(sb.toString());
    }

    private Object parseNumericValue(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        if (INTEGER_PATTERN.matcher(value).matches()) {
            return Long.parseLong(value);
        }
        if (DECIMAL_PATTERN.matcher(value).matches()) {
            return Double.parseDouble(value);
        }
        return value;
    }

    private java.util.List<Object> resolveListReferences(java.util.List<?> list) {
        java.util.List<Object> resolved = new java.util.ArrayList<>();
        for (Object item : list) {
            resolved.add(resolveConfigValue(item));
        }
        return resolved;
    }

    public void setTag(String key, Object value) {
        tags.put(key, value);
    }

    public Object getTag(String key) {
        return tags.get(key);
    }

    public void markSuccess(Object result) {
        this.status = FlowConstants.STATUS_SUCCESS;
        this.result = result;
        log.info("流程执行成功: executionId={}, flowId={}, duration={}ms",
                executionId, flowId, getDuration());
    }

    public void markFailed(String errorMessage) {
        this.status = FlowConstants.STATUS_FAILED;
        this.errorMessage = errorMessage;
        log.error("流程执行失败: executionId={}, flowId={}, error={}",
                executionId, flowId, errorMessage);
    }

    public void markCancelled() {
        this.status = FlowConstants.STATUS_CANCELLED;
        log.warn("流程执行取消: executionId={}, flowId={}", executionId, flowId);
    }

    public void setCompletionCallback(Runnable callback) {
        this.completionCallback = callback;
    }

    public void invokeCompletionCallback() {
        if (completionCallback != null) {
            try {
                completionCallback.run();
            } catch (Exception e) {
                log.error("执行完成回调异常: {}", e.getMessage(), e);
            }
        }
    }

    public long getDuration() {
        return System.currentTimeMillis() - startTime;
    }

    public boolean isRunning() {
        return FlowConstants.STATUS_RUNNING.equals(status);
    }

    public boolean isSuccess() {
        return FlowConstants.STATUS_SUCCESS.equals(status);
    }

    public boolean isFailed() {
        return FlowConstants.STATUS_FAILED.equals(status);
    }

    public String getExecutionSummary() {
        return String.format(
            "执行ID: %s, 项目ID: %s, 流程ID: %s, 触发方式: %s, 状态: %s, 时长: %dms, 调用链深度: %d",
            executionId, projectId, flowId, triggerType, status, getDuration(), callChain.size()
        );
    }
}
