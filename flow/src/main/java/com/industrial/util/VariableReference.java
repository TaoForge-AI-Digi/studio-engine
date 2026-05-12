package com.industrial.util;

import com.industrial.constant.FlowConstants;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 变量引用解析工具类
 * 统一处理变量引用的解析和构建，避免重复代码
 */
public final class VariableReference {

    private static final Pattern VAR_REF_PATTERN = Pattern.compile("\\$\\{([^}]+)}");

    private VariableReference() {
    }

    /**
     * 提取变量引用中的变量名
     * 例如: ${flow1_0_variable1} -> variable1
     *
     * @param varRef 变量引用字符串
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @return 变量名，如果格式不匹配返回null
     */
    public static String extractVarName(String varRef, String flowId, int nodeSeq) {
        String stripped = stripBraces(varRef);
        String expectedPrefix = flowId + FlowConstants.VARIABLE_REFERENCE_SEPARATOR + nodeSeq + FlowConstants.VARIABLE_REFERENCE_SEPARATOR;
        return stripped.startsWith(expectedPrefix) ? stripped.substring(expectedPrefix.length()) : null;
    }

    /**
     * 从变量引用中提取节点序号
     *
     * @param varRef 变量引用字符串
     * @param flowId 流程ID
     * @return 节点序号，如果格式不匹配返回0
     */
    public static int extractNodeSeq(String varRef, String flowId) {
        String stripped = stripBraces(varRef);
        String expectedPrefix = flowId + FlowConstants.VARIABLE_REFERENCE_SEPARATOR;
        if (!stripped.startsWith(expectedPrefix)) {
            return 0;
        }

        String remainder = stripped.substring(expectedPrefix.length());
        int sepIndex = remainder.indexOf(FlowConstants.VARIABLE_REFERENCE_SEPARATOR);
        if (sepIndex > 0) {
            try {
                return Integer.parseInt(remainder.substring(0, sepIndex));
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    /**
     * 从纯变量引用字符串中提取节点序号（不依赖flowId）
     * 例如: "flowId_3_sn" -> 3
     *
     * @param varRef 变量引用字符串
     * @return 节点序号，如果格式不匹配返回0
     */
    public static int extractNodeSeqFromPlain(String varRef) {
        if (varRef == null) {
            return 0;
        }
        String stripped = stripBraces(varRef);
        String[] parts = stripped.split(Pattern.quote(FlowConstants.VARIABLE_REFERENCE_SEPARATOR));
        if (parts.length >= 2) {
            try {
                return Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    /**
     * 移除变量引用的 ${} 包裹
     *
     * @param varRef 变量引用字符串
     * @return 移除包裹后的字符串
     */
    public static String stripBraces(String varRef) {
        if (varRef == null) {
            return "";
        }
        if (varRef.startsWith("${")) {
            varRef = varRef.substring(2);
        }
        if (varRef.endsWith("}")) {
            varRef = varRef.substring(0, varRef.length() - 1);
        }
        return varRef;
    }

    /**
     * 构建完整的变量引用字符串
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varName 变量名
     * @return 完整的变量引用 ${flowId_nodeSeq_varName}
     */
    public static String build(String flowId, int nodeSeq, String varName) {
        return "${" + flowId + FlowConstants.VARIABLE_REFERENCE_SEPARATOR + nodeSeq + FlowConstants.VARIABLE_REFERENCE_SEPARATOR + varName + "}";
    }

    /**
     * 构建不带花括号的变量引用
     *
     * @param flowId 流程ID
     * @param nodeSeq 节点序号
     * @param varName 变量名
     * @return 变量引用 flowId_nodeSeq_varName
     */
    public static String buildPlain(String flowId, int nodeSeq, String varName) {
        return flowId + FlowConstants.VARIABLE_REFERENCE_SEPARATOR + nodeSeq + FlowConstants.VARIABLE_REFERENCE_SEPARATOR + varName;
    }

    /**
     * 检查字符串是否为全局变量引用
     *
     * @param ref 变量引用字符串
     * @return 是否为全局变量引用
     */
    public static boolean isGlobalReference(String ref) {
        return ref != null && ref.startsWith("global:");
    }

    /**
     * 检查字符串是否为节点变量引用
     *
     * @param ref 变量引用字符串
     * @return 是否为节点变量引用
     */
    public static boolean isNodeReference(String ref) {
        return ref != null && (ref.startsWith("${") || ref.contains(FlowConstants.VARIABLE_REFERENCE_SEPARATOR));
    }

    /**
     * 解析变量引用为组成部分
     *
     * @param varRef 变量引用字符串
     * @return 解析结果，包含flowId、nodeSeq、varName，如果解析失败返回null
     */
    public static VarRefComponents parse(String varRef) {
        String stripped = stripBraces(varRef);
        String[] parts = stripped.split(Pattern.quote(FlowConstants.VARIABLE_REFERENCE_SEPARATOR));
        if (parts.length >= 3) {
            try {
                return new VarRefComponents(parts[0], Integer.parseInt(parts[1]), parts[2]);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * 变量引用组件
     */
    public record VarRefComponents(String flowId, int nodeSeq, String varName) {
    }
}
