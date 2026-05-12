package com.industrial.util;

import lombok.extern.slf4j.Slf4j;

/**
 * 通用写入内容解析工具类
 * 统一处理写入值的解析，支持固定值、全局变量、节点输出变量引用
 */
@Slf4j
public class WriteValueResolver {

    private WriteValueResolver() {
    }

    /**
     * 解析写入值
     * 支持的格式：
     * - 字符串：直接返回
     * - 数字字符串：转换为对应数字类型
     * - Map{type:fixed}: 返回fixed字段值
     * - Map{type:global,globalId:xxx}: 返回全局变量值
     * - Map{type:node,var:xxx}: 返回节点输出变量值
     *
     * @param resolver 变量引用解析器
     * @param writeValueConfig 写入值配置
     * @return 解析后的值
     */
    public static Object resolve(VariableResolver.ReferenceResolver resolver, Object writeValueConfig) {
        if (writeValueConfig == null) {
            return null;
        }

        if (writeValueConfig instanceof String str) {
            return parseStringValue(str);
        }

        if (writeValueConfig instanceof java.util.Map) {
            return VariableResolver.resolve(writeValueConfig, resolver);
        }

        return writeValueConfig;
    }

    /**
     * 解析字符串类型的写入值
     * 如果是变量引用格式（包含:分隔符），则解析引用
     * 如果是数字字符串，尝试转换为对应数字类型
     *
     * @param str 字符串值
     * @return 解析后的值
     */
    public static Object parseStringValue(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }

        // 如果是变量引用格式（包含:分隔符），则解析引用
        if (str.contains(":")) {
            return str;
        }

        // 如果是纯数字字符串，尝试转换为数字
        try {
            if (str.matches("-?\\d+")) {
                return Long.parseLong(str);
            } else if (str.matches("-?\\d+\\.\\d+")) {
                return Double.parseDouble(str);
            }
        } catch (NumberFormatException ignored) {
        }

        return str;
    }

    /**
     * 解析节点输出变量引用
     *
     * @param resolver 变量引用解析器
     * @param varRef 变量引用（格式：flowId:nodeSeq:varName）
     * @return 解析后的值
     */
    public static Object resolveNodeReference(VariableResolver.ReferenceResolver resolver, String varRef) {
        return VariableResolver.resolve(varRef, resolver);
    }

    /**
     * 解析全局变量引用
     *
     * @param resolver 变量引用解析器
     * @param globalId 全局变量ID
     * @return 解析后的值
     */
    public static Object resolveGlobalReference(VariableResolver.ReferenceResolver resolver, String globalId) {
        return VariableResolver.resolve(java.util.Map.of("type", "global", "globalId", globalId), resolver);
    }
}
