package com.industrial.model.schema.flow;

import com.industrial.model.schema.AbstractFlowNodeDefinition;
import com.industrial.model.schema.FlowNodeDefinition.ConfigProperty;
import com.industrial.model.schema.FlowNodeDefinition.PortDefinition;

import java.util.List;
import java.util.Map;

/**
 * 触发异步流程节点定义
 */
public class TriggerFlowNodeDefinition extends AbstractFlowNodeDefinition {

    @Override
    public String getDescription() {
        return "异步触发子流程，不等待子流程完成立即继续执行";
    }

    @Override
    public Map<String, PortDefinition> getOutputPorts() {
        return Map.of(
                "output", new PortDefinition("output", "输出", false)
        );
    }

    @Override
    public List<ConfigProperty> getConfigProperties() {
        return List.of(
                new ConfigProperty("targetFlowId", "目标流程", "flow_selector", true, "", "选择要触发的子流程"),
                new ConfigProperty("targetFlowName", "目标流程名称", "text", false, "", "目标流程名称，用于日志显示"),
                new ConfigProperty("timeout", "超时时间(秒)", "number", false, "30", "超时时间，单位秒"),
                new ConfigProperty("waitForCompletion", "等待完成", "switch", false, "false", "是否等待子流程完成（永远为false）"),
                new ConfigProperty("retryCount", "重试次数", "number", false, "0", "触发失败时的重试次数"),
                new ConfigProperty("retryInterval", "重试间隔(秒)", "number", false, "5", "重试间隔时间，单位秒"),
                new ConfigProperty("enableErrorNotification", "错误通知", "switch", false, "false", "触发失败时是否发送错误通知"),
                new ConfigProperty("inputs", "输入参数", "kv", false, "{}", "传递给子流程的输入参数")
        );
    }

    @Override
    public Map<String, List<ConfigProperty>> getConfigPropertiesGrouped() {
        return Map.of(
                "流程配置", List.of(
                        new ConfigProperty("targetFlowId", "目标流程", "flow_selector", true, "", "选择要触发的子流程"),
                        new ConfigProperty("targetFlowName", "目标流程名称", "text", false, "", "目标流程名称，用于日志显示"),
                        new ConfigProperty("timeout", "超时时间(秒)", "number", false, "30", "超时时间，单位秒")
                ),
                "执行配置", List.of(
                        new ConfigProperty("waitForCompletion", "等待完成", "switch", false, "false", "是否等待子流程完成（永远为false）"),
                        new ConfigProperty("retryCount", "重试次数", "number", false, "0", "触发失败时的重试次数"),
                        new ConfigProperty("retryInterval", "重试间隔(秒)", "number", false, "5", "重试间隔时间，单位秒"),
                        new ConfigProperty("enableErrorNotification", "错误通知", "switch", false, "false", "触发失败时是否发送错误通知")
                ),
                "参数配置", List.of(
                        new ConfigProperty("inputs", "输入参数", "kv", false, "{}", "传递给子流程的输入参数")
                )
        );
    }
}
