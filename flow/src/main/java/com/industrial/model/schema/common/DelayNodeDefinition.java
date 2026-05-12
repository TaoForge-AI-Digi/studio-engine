package com.industrial.model.schema.common;

import com.industrial.model.schema.AbstractFlowNodeDefinition;

import java.util.List;
import java.util.Map;

/**
 * 延迟节点定义
 */
public class DelayNodeDefinition extends AbstractFlowNodeDefinition {

    @Override
    public String getDescription() {
        return "使流程延迟执行一段时间";
    }

    @Override
    public List<ConfigProperty> getConfigProperties() {
        return List.of(
                new ConfigProperty("duration", "延迟时间", "number", true, "3", "输入延迟时间"),
                new ConfigProperty("unit", "时间单位", "select", true, "s", "s:秒,m:分钟,h:小时,ms:毫秒")
        );
    }

    @Override
    public Map<String, List<ConfigProperty>> getConfigPropertiesGrouped() {
        return Map.of(
                "基础配置", List.of(
                        new ConfigProperty("duration", "延迟时间", "number", true, "3", "输入延迟时间"),
                        new ConfigProperty("unit", "时间单位", "select", true, "s", "s:秒,m:分钟,h:小时,ms:毫秒")
                )
        );
    }
}
