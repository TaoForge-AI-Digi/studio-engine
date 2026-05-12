package com.industrial.registry;

import com.industrial.model.schema.FlowNodeDefinition;
import com.industrial.node.FlowNodeExecutor;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

/**
 * 节点自动注册器 - 统一注册节点执行器和节点定义
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NodeAutoRegistrar {

    private final FlowNodeRegistry nodeRegistry;
    private final ApplicationContext applicationContext;

    @PostConstruct
    public void autoRegister() {
        log.info("开始自动扫描并注册流程节点...");

        registerNodeExecutors();
        registerNodeDefinitions();

        log.info("节点自动注册完成，共注册 {} 个执行器, {} 个定义",
                nodeRegistry.getRegisteredTypes().size(), getDefinitionCount());
        log.debug("节点注册状态:\n{}", nodeRegistry.getStatusSummary());
    }

    private void registerNodeExecutors() {
        Map<String, FlowNodeExecutor> executors = applicationContext.getBeansOfType(FlowNodeExecutor.class);

        if (executors.isEmpty()) {
            log.warn("未发现任何流程节点实现类");
            return;
        }

        int registeredCount = 0;
        for (FlowNodeExecutor executor : executors.values()) {
            try {
                if (executor.getClass().getName().contains("AutoRegistrar")) {
                    continue;
                }
                nodeRegistry.register(executor);
                registeredCount++;
            } catch (Exception e) {
                log.error("注册节点执行器失败: {}, 错误: {}", executor.getClass().getName(), e.getMessage());
            }
        }
        log.info("已注册 {} 个节点执行器", registeredCount);
    }

    private void registerNodeDefinitions() {
        Map<String, FlowNodeDefinition> definitions = applicationContext.getBeansOfType(FlowNodeDefinition.class);
        for (FlowNodeDefinition definition : definitions.values()) {
            try {
                nodeRegistry.registerDefinition(definition);
            } catch (Exception e) {
                log.error("注册节点定义失败: {}, 错误: {}", definition.getNodeType(), e.getMessage());
            }
        }
        log.info("已注册 {} 个节点定义", definitions.size());
    }

    private int getDefinitionCount() {
        return nodeRegistry.getClass().getDeclaredFields().length;
    }

    public void reScanAndRegister() {
        log.info("开始重新扫描并注册流程节点...");
        autoRegister();
    }

    public Set<String> getRegisteredTypes() {
        return nodeRegistry.getRegisteredTypes();
    }
}
