package com.industrial.node.common;

import com.industrial.annotation.MaxOutputVariables;
import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.common.BizException;
import com.industrial.config.FlowEngineConfig;
import com.industrial.constant.FlowConstants;
import com.industrial.context.FlowExecutionContext;
import com.industrial.model.FlowNode;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.util.JsonFileReader;
import com.industrial.util.TypeConvertUtil;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_VARIABLES_UPDATE)
@NodeName("全局变量修改")
@NodeCategory(tag = "common", name = "通用", icon = "")
@MaxOutputVariables(0)
public class VariablesUpdateNodeExecutor implements FlowNodeExecutor {

    @Override
    public void validateConfig(Map<String, Object> config) {
        if (config == null || config.isEmpty()) {
            throw BizException.validateFailed("配置不能为空");
        }
        String condition = TypeConvertUtil.toString(config.get("condition"));
        if (condition == null || condition.isEmpty()) {
            throw BizException.validateFailed("condition 不能为空");
        }
        if (!condition.contains("=")) {
            throw BizException.validateFailed("condition 必须包含 = 号");
        }
        // 全角等号也可以
        if (condition.replace("＝", "=").indexOf('=') == -1) {
            throw BizException.validateFailed("condition 必须包含 = 号");
        }
    }

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        FlowNode currentNode = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (currentNode == null) {
            throw BizException.validateFailed("节点配置不存在");
        }

        // value_bind 节点的 condition 格式为: ${global:varId}=value
        // 其中 ${global:varId} 是要设置的目标变量，不是要解析的引用
        // 因此需要直接使用原始 condition，而不是通过 resolveConfig 解析
        String condition = TypeConvertUtil.toString(currentNode.getConfig().get("condition"));
        if (condition == null || condition.isEmpty()) {
            throw BizException.validateFailed("condition 不能为空");
        }

        String variableId = extractVariableIdFromCondition(condition);
        if (variableId == null || variableId.isEmpty()) {
            throw BizException.validateFailed("无法从 condition 中解析出目标全局变量ID");
        }

        int equalIndex = condition.indexOf('=');  // char 类型可以匹配全角和半角等号
        if (equalIndex == -1) {
            throw BizException.validateFailed("condition 必须包含 = 号");
        }
        Object value = resolveValue(condition.substring(equalIndex + 1).trim(), context);

        if (value == null) {
            throw BizException.validateFailed("无法从 condition 中解析出值");
        }

        updateGlobalVariable(context.getProjectId(), variableId, value);
        log.info("全局变量修改完成: projectId={}, variableId={}, value={}",
                context.getProjectId(), variableId, value);
    }

    private String extractVariableIdFromCondition(String condition) {
        int equalIndex = condition.indexOf('=');
        if (equalIndex <= 0) {
            return null;
        }
        String leftPart = condition.substring(0, equalIndex).trim();

        // 情况1: 标准格式 ${global:xxx}=value 或 ${global:xxx} = value
        if (leftPart.startsWith("${") && leftPart.endsWith("}")) {
            leftPart = leftPart.substring(2, leftPart.length() - 1);
        }
        // 情况2: 不带右括号的格式 ${global:xxx}=value
        else if (leftPart.startsWith("${")) {
            leftPart = leftPart.substring(2);
        }

        if (leftPart.startsWith(FlowConstants.GLOBAL_VARIABLE_PREFIX)) {
            leftPart = leftPart.substring(FlowConstants.GLOBAL_VARIABLE_PREFIX.length());
            int colonIndex = leftPart.indexOf(':');
            return colonIndex > 0 ? leftPart.substring(0, colonIndex) : leftPart;
        }
        return null;
    }

    private Object resolveValue(String valueStr, FlowExecutionContext context) {
        if (valueStr == null || valueStr.isEmpty()) {
            return null;
        }
        if (valueStr.contains("${")) {
            return context.resolveReference(valueStr);
        }
        return parseNumericValue(valueStr);
    }

    private Object parseNumericValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return value;
        }
        try {
            if (value.matches("-?\\d+")) {
                return Long.parseLong(value);
            } else if (value.matches("-?\\d+\\.\\d+")) {
                return Double.parseDouble(value);
            }
        } catch (NumberFormatException ignored) {
        }
        return value;
    }

    private void updateGlobalVariable(String projectId, String variableId, Object value) {
        String variablePath = FlowEngineConfig.getVariableFilePath(projectId, variableId);

        if (!JsonFileReader.exists(variablePath)) {
            throw BizException.validateFailed("全局变量不存在: " + variableId);
        }

        String content = JsonFileReader.readAsString(variablePath);
        if (content == null) {
            throw BizException.validateFailed("读取全局变量失败: " + variableId);
        }

        JSONObject varJson = JSONObject.parseObject(content);
        varJson.put("currentValue", value);
        varJson.put("updateTime", System.currentTimeMillis());
        JsonFileReader.write(variablePath, varJson);
    }
}
