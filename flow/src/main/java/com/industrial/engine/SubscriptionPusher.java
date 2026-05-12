package com.industrial.engine;

import com.alibaba.fastjson2.JSONObject;
import com.industrial.config.FlowEngineConfig;
import com.industrial.constant.FlowConstants;
import com.industrial.context.FlowExecutionContext;
import com.industrial.model.FlowNode;
import com.industrial.model.VariableDefinition;
import com.industrial.util.VariableReference;
import com.industrial.util.VariableResolver;
import com.industrial.websocket.FlowSubscriptionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionPusher {

    private static final String GLOBAL_PREFIX = "global:";

    private final FlowSubscriptionManager subscriptionManager;

    public void pushIfNeeded(FlowExecutionContext context, FlowNode currentNode) {
        if (!hasOutputs(currentNode)) {
            log.debug("[推送跳过] nodeSeq={}, 原因：节点无输出变量", currentNode.getSeq());
            return;
        }

        String projectId = context.getProjectId();
        Set<String> subscribedVars = subscriptionManager.getSubscribedVariables(projectId);
        if (subscribedVars.isEmpty()) {
            log.debug("[推送跳过] projectId={}, 原因：前端未订阅任何变量", projectId);
            return;
        }

        Set<String> currentOutputs = buildOutputRefs(context, currentNode);
        Set<String> matchedVars = new HashSet<>(subscribedVars);
        matchedVars.retainAll(currentOutputs);
        if (matchedVars.isEmpty()) {
            log.debug("[推送跳过] nodeSeq={}, 原因：前端订阅的变量不在该节点输出, 订阅={}, 节点输出={}",
                    currentNode.getSeq(), subscribedVars, currentOutputs);
            return;
        }

        pushSubscriptions(context, currentNode, matchedVars);
    }

    private boolean hasOutputs(FlowNode node) {
        return node.getOutputs() != null && !node.getOutputs().isEmpty();
    }

    private Set<String> buildOutputRefs(FlowExecutionContext context, FlowNode node) {
        Set<String> refs = new HashSet<>();
        String flowId = context.getFlowId();
        int nodeSeq = node.getSeq() != null ? node.getSeq() : 0;

        for (String varName : node.getOutputs().keySet()) {
            refs.add(VariableReference.buildPlain(flowId, nodeSeq, varName));
        }
        return refs;
    }

    private void pushSubscriptions(FlowExecutionContext context, FlowNode currentNode, Set<String> matchedVars) {
        String projectId = context.getProjectId();
        String flowId = context.getFlowId();

        Set<String> allSubscribedVars = subscriptionManager.getSubscribedVariables(projectId);
        Map<String, Object> values = new HashMap<>();

        for (String varRef : allSubscribedVars) {
            Object value;
            String dataType = null;
            FlowNode varNode = currentNode;

            if (VariableReference.isGlobalReference(varRef)) {
                String variableId = varRef.substring(GLOBAL_PREFIX.length());
                value = VariableResolver.resolveGlobalVariable(projectId, variableId);
                dataType = getGlobalVariableDataType(projectId, variableId);
            } else {
                String varRefFlowId = extractFlowIdFromVarRef(varRef);
                int varNodeSeq = VariableReference.extractNodeSeqFromPlain(varRef);

                if (varRefFlowId == null) {
                    varRefFlowId = flowId;
                }

                if (varNodeSeq <= 0) {
                    continue;
                }

                if (varRefFlowId.equals(flowId) && varNodeSeq == currentNode.getSeq()) {
                    varNode = currentNode;
                } else {
                    varNode = context.findNodeBySeq(flowId, varNodeSeq);
                }

                value = context.resolveNodeVariableFromAnyContext(varRefFlowId, varNodeSeq, extractVarNameFromVarRef(varRef));
                if (value == null || "".equals(value)) {
                    value = getDefaultFromNodeOutputs(varNode, varRef, varRefFlowId, varNodeSeq);
                }
                dataType = getNodeOutputDataType(varNode, varRef, varRefFlowId, varNodeSeq);
            }

            Object finalValue = convertByDataType(value, dataType);
            values.put(varRef, finalValue != null ? finalValue : "");
        }

        // 推送所有订阅变量的当前值
        if (!values.isEmpty()) {
            log.debug("[执行推送] projectId={}, nodeSeq={}, 推送变量数={}, values={}",
                    projectId, currentNode.getSeq(), values.size(), values);
            subscriptionManager.pushValues(projectId, values);
        }
    }

    private String extractFlowIdFromVarRef(String varRef) {
        if (varRef == null) {
            return null;
        }
        String stripped = VariableReference.stripBraces(varRef);
        int firstSep = stripped.indexOf(FlowConstants.VARIABLE_REFERENCE_SEPARATOR);
        if (firstSep > 0) {
            return stripped.substring(0, firstSep);
        }
        return null;
    }

    private String extractVarNameFromVarRef(String varRef) {
        if (varRef == null) {
            return null;
        }
        String stripped = VariableReference.stripBraces(varRef);
        String[] parts = stripped.split(FlowConstants.VARIABLE_REFERENCE_SEPARATOR);
        if (parts.length >= 3) {
            if (parts.length == 3) {
                return parts[2];
            }
            StringBuilder varName = new StringBuilder(parts[2]);
            for (int i = 3; i < parts.length; i++) {
                varName.append(":").append(parts[i]);
            }
            return varName.toString();
        }
        return null;
    }

    private String getGlobalVariableDataType(String projectId, String variableId) {
        try {
            String variableFilePath = FlowEngineConfig.getVariableFilePath(projectId, variableId);
            String content = com.industrial.util.JsonFileReader.readAsString(variableFilePath);
            if (content != null) {
                JSONObject varJson = JSONObject.parseObject(content);
                return varJson.getString("dataType");
            }
        } catch (Exception e) {
            log.debug("获取全局变量类型失败: projectId={}, variableId={}, error={}",
                    projectId, variableId, e.getMessage());
        }
        return null;
    }

    private String getNodeOutputDataType(FlowNode node, String varRef, String flowId, int nodeSeq) {
        if (node == null || node.getOutputs() == null) {
            return null;
        }
        String varName = VariableReference.extractVarName(varRef, flowId, nodeSeq);
        if (varName == null) {
            return null;
        }
        VariableDefinition varDef = node.getOutputs().get(varName);
        return varDef != null ? varDef.getType() : null;
    }

    private Object convertByDataType(Object value, String dataType) {
        return value;
    }


    private Object getDefaultFromNodeOutputs(FlowNode node, String varRef, String flowId, int nodeSeq) {
        if (node == null || node.getOutputs() == null) {
            return "";
        }
        String varName = VariableReference.extractVarName(varRef, flowId, nodeSeq);
        if (varName == null) {
            return "";
        }
        VariableDefinition varDef = node.getOutputs().get(varName);
        if (varDef != null && varDef.isHasDefaultValue()) {
            return varDef.getDefaultValue();
        }
        return "";
    }
}
