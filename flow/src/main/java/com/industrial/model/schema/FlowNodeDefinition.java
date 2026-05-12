package com.industrial.model.schema;

import java.util.List;
import java.util.Map;

/**
 * 流程节点定义接口
 * 定义节点的基本信息，包括类型、名称、分组、配置等元数据
 */
public interface FlowNodeDefinition {

    /**
     * 获取节点类型
     * 唯一标识一个节点类型
     *
     * @return 节点类型字符串
     */
    String getNodeType();

    /**
     * 获取节点名称
     * 用于前端显示
     *
     * @return 节点显示名称
     */
    String getNodeName();

    /**
     * 获取节点分组标签
     *
     * @return 分组标签，如 "common"、"flow_trigger"
     */
    String getCategoryTag();

    /**
     * 获取节点分组名称
     *
     * @return 分组中文名称
     */
    String getCategoryName();

    /**
     * 获取节点分组图标
     *
     * @return 分组图标
     */
    String getCategoryIcon();

    /**
     * 获取节点描述
     *
     * @return 节点功能描述
     */
    default String getDescription() {
        return "";
    }

    /**
     * 获取节点版本
     *
     * @return 版本号
     */
    default String getVersion() {
        return "1.0.0";
    }

    /**
     * 获取输入端口定义
     * key: 端口名称, value: 端口元数据
     *
     * @return 输入端口映射
     */
    default Map<String, PortDefinition> getInputPorts() {
        return Map.of("input", new PortDefinition("input", "输入", true));
    }

    /**
     * 获取输出端口定义
     *
     * @return 输出端口映射
     */
    default Map<String, PortDefinition> getOutputPorts() {
        return Map.of("output", new PortDefinition("output", "输出", false));
    }

    /**
     * 获取输出变量定义
     *
     * @return 输出变量列表
     */
    default List<VariableDefinition> getOutputVariables() {
        return List.of();
    }

    /**
     * 获取节点配置属性定义
     *
     * @return 配置属性列表
     */
    default List<ConfigProperty> getConfigProperties() {
        return List.of();
    }

    /**
     * 获取节点配置属性定义（按分组）
     *
     * @return 配置属性分组映射
     */
    default Map<String, List<ConfigProperty>> getConfigPropertiesGrouped() {
        return Map.of("基础配置", getConfigProperties());
    }

    /**
     * 获取节点支持的最大输出变量数
     * 用于前端显示节点可配置的输出变量数量上限
     *
     * @return 最大输出变量数，默认0表示不支持输出变量
     */
    default int getMaxOutputVariables() {
        return 0;
    }

    /**
     * 端口定义
     */
    record PortDefinition(
            String name,
            String label,
            boolean isInput
    ) {}

    /**
     * 变量定义
     */
    record VariableDefinition(
            String name,
            String label,
            String type,
            String description
    ) {}

    /**
     * 配置属性定义
     */
    record ConfigProperty(
            String name,
            String label,
            String type,
            boolean required,
            String defaultValue,
            String placeholder,
            List<OptionItem> options,
            String description
    ) {
        public ConfigProperty(String name, String label, String type, boolean required, String defaultValue) {
            this(name, label, type, required, defaultValue, "", List.of(), "");
        }

        public ConfigProperty(String name, String label, String type, boolean required, String defaultValue, String placeholder) {
            this(name, label, type, required, defaultValue, placeholder, List.of(), "");
        }

        public ConfigProperty(String name, String label, String type, boolean required, String defaultValue, String placeholder, String description) {
            this(name, label, type, required, defaultValue, placeholder, List.of(), description);
        }
    }

    /**
     * 选项项（用于下拉选择）
     */
    record OptionItem(String label, String value) {}
}
