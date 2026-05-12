package com.industrial.util;

import com.industrial.config.FlowEngineConfig;
import com.industrial.constant.FlowConstants;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
public class VariableResolver {

    private VariableResolver() {
    }

    @SuppressWarnings("unchecked")
    public static Object resolve(Object valueConfig, ReferenceResolver resolver) {
        if (valueConfig == null) {
            return null;
        }

        if (valueConfig instanceof String str) {
            return str;
        }

        if (valueConfig instanceof java.util.Map) {
            java.util.Map<String, Object> valueMap = (java.util.Map<String, Object>) valueConfig;
            String type = TypeConvertUtil.toString(valueMap.get("type"));

            return switch (type) {
                case "fixed" -> valueMap.get("fixed");
                case "global" -> {
                    String globalId = TypeConvertUtil.toString(valueMap.get("globalId"));
                    yield globalId != null && !globalId.isEmpty()
                            ? resolver.resolveGlobal(globalId)
                            : null;
                }
                case "node" -> {
                    String varRef = TypeConvertUtil.toString(valueMap.get("var"));
                    yield varRef != null && !varRef.isEmpty()
                            ? resolver.resolveNode(varRef)
                            : null;
                }
                default -> valueConfig;
            };
        }

        return valueConfig;
    }

    public static Object resolveGlobalVariable(String projectId, String variableId) {
        log.debug("[全局变量解析] projectId={}, variableId={}", projectId, variableId);

        Path variableFilePath = Paths.get(FlowEngineConfig.getVariableFilePath(projectId, variableId));

        if (!Files.exists(variableFilePath)) {
            log.warn("[全局变量] 变量文件不存在: {}", variableFilePath);
            return "";
        }

        try {
            String content = Files.readString(variableFilePath);
            JSONObject varJson = JSONObject.parseObject(content);
            return extractValue(varJson);
        } catch (IOException e) {
            log.error("[全局变量] 读取变量文件失败: {}, error={}", variableFilePath, e.getMessage());
            return "";
        }
    }

    private static Object extractValue(JSONObject varJson) {
        Object value = getJsonValue(varJson, FlowConstants.FIELD_CURRENT_VALUE);
        if (TypeConvertUtil.hasValue(value)) {
            return value;
        }

        value = getJsonValue(varJson, FlowConstants.FIELD_DEFAULT_VALUE);
        if (TypeConvertUtil.hasValue(value)) {
            return value;
        }

        return "";
    }

    private static Object getJsonValue(JSONObject json, String fieldName) {
        if (json.containsKey(fieldName)) {
            return json.get(fieldName);
        }
        return null;
    }

    public interface ReferenceResolver {
        Object resolveGlobal(String globalId);
        Object resolveNode(String varRef);
    }

    public static class FlowContextResolver implements ReferenceResolver {
        private final com.industrial.context.FlowExecutionContext context;

        public FlowContextResolver(com.industrial.context.FlowExecutionContext context) {
            this.context = context;
        }

        @Override
        public Object resolveGlobal(String globalId) {
            return context.resolveReference("global:" + globalId);
        }

        @Override
        public Object resolveNode(String varRef) {
            return context.resolveReference("${" + varRef + "}");
        }
    }
}
