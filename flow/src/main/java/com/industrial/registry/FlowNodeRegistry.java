package com.industrial.registry;

import com.industrial.annotation.NodeCategory;
import com.industrial.exception.NodeNotRegisteredException;
import com.industrial.model.schema.FlowNodeDefinition;
import com.industrial.node.FlowNodeExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class FlowNodeRegistry {

    private final Map<String, FlowNodeExecutor> nodeRegistry = new ConcurrentHashMap<>();
    private final Map<String, FlowNodeDefinition> nodeDefinitions = new ConcurrentHashMap<>();
    private final Map<String, String> nodeClassNames = new ConcurrentHashMap<>();
    private final Map<String, String> nodeCategoryTags = new ConcurrentHashMap<>();
    private final Map<String, String> nodeCategoryNames = new ConcurrentHashMap<>();

    public void register(FlowNodeExecutor executor) {
        if (executor == null) {
            log.warn("尝试注册空的节点执行器");
            return;
        }
        String nodeType = executor.getNodeType();
        if (nodeType == null || nodeType.isEmpty()) {
            log.warn("节点执行器 {} 未指定节点类型，跳过注册", executor.getClass().getName());
            return;
        }

        nodeRegistry.put(nodeType, executor);
        nodeClassNames.put(nodeType, executor.getClass().getName());

        NodeCategory annotation = executor.getClass().getAnnotation(NodeCategory.class);
        if (annotation != null) {
            nodeCategoryTags.put(nodeType, annotation.tag());
            nodeCategoryNames.put(nodeType, annotation.name());
        }

        log.info("节点注册成功: type={}, class={}", nodeType, executor.getClass().getName());
    }

    public void registerDefinition(FlowNodeDefinition definition) {
        if (definition == null) {
            log.warn("尝试注册空的节点定义");
            return;
        }
        String nodeType = definition.getNodeType();
        if (nodeType == null || nodeType.isEmpty()) {
            log.warn("节点定义 {} 未指定节点类型，跳过注册", definition.getClass().getName());
            return;
        }

        nodeDefinitions.put(nodeType, definition);
        log.info("节点定义注册成功: type={}, class={}", nodeType, definition.getClass().getName());
    }

    public void registerDefinitions(FlowNodeDefinition... definitions) {
        if (definitions != null) {
            for (FlowNodeDefinition definition : definitions) {
                registerDefinition(definition);
            }
        }
    }

    public void registerAll(FlowNodeExecutor... executors) {
        if (executors != null) {
            for (FlowNodeExecutor executor : executors) {
                register(executor);
            }
        }
    }

    public FlowNodeExecutor getNode(String nodeType) {
        FlowNodeExecutor executor = nodeRegistry.get(nodeType);
        if (executor == null) {
            throw new NodeNotRegisteredException(nodeType);
        }
        return executor;
    }

    public FlowNodeExecutor findNode(String nodeType) {
        return nodeRegistry.get(nodeType);
    }

    public FlowNodeDefinition getNodeDefinition(String nodeType) {
        FlowNodeDefinition definition = nodeDefinitions.get(nodeType);
        if (definition != null) {
            return definition;
        }
        FlowNodeExecutor executor = nodeRegistry.get(nodeType);
        if (executor != null) {
            return new ExecutorBasedDefinition(executor);
        }
        return null;
    }

    private static class ExecutorBasedDefinition implements FlowNodeDefinition {
        private final FlowNodeExecutor executor;

        public ExecutorBasedDefinition(FlowNodeExecutor executor) {
            this.executor = executor;
        }

        @Override
        public String getNodeType() {
            return executor.getNodeType();
        }

        @Override
        public String getNodeName() {
            return executor.getNodeName();
        }

        @Override
        public String getCategoryTag() {
            return executor.getCategoryTag();
        }

        @Override
        public String getCategoryName() {
            return executor.getCategoryName();
        }

        @Override
        public String getCategoryIcon() {
            return executor.getCategoryIcon();
        }

        @Override
        public int getMaxOutputVariables() {
            return executor.getMaxOutputVariables();
        }
    }

    public boolean isRegistered(String nodeType) {
        return nodeRegistry.containsKey(nodeType);
    }

    public Set<String> getRegisteredTypes() {
        return Set.copyOf(nodeRegistry.keySet());
    }

    public int getRegisteredCount() {
        return nodeRegistry.size();
    }

    public FlowNodeExecutor unregister(String nodeType) {
        FlowNodeExecutor removed = nodeRegistry.remove(nodeType);
        nodeClassNames.remove(nodeType);
        nodeCategoryTags.remove(nodeType);
        nodeCategoryNames.remove(nodeType);
        if (removed != null) {
            log.info("节点已注销: type={}", nodeType);
        }
        return removed;
    }

    public void clearAll() {
        int count = nodeRegistry.size();
        nodeRegistry.clear();
        nodeDefinitions.clear();
        nodeClassNames.clear();
        nodeCategoryTags.clear();
        nodeCategoryNames.clear();
        log.warn("已清空所有节点注册，共 {} 个", count);
    }

    public String getStatusSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("节点注册器状态:\n");
        sb.append("  已注册节点数量: ").append(nodeRegistry.size()).append("\n");
        sb.append("  节点类型列表:\n");
        for (Map.Entry<String, String> entry : nodeClassNames.entrySet()) {
            sb.append("    - ").append(entry.getKey()).append(" -> ").append(entry.getValue()).append("\n");
        }
        return sb.toString();
    }

    public java.util.List<String> checkRequiredNodes(String... requiredTypes) {
        return java.util.Arrays.stream(requiredTypes)
                .filter(type -> !isRegistered(type))
                .toList();
    }

    public Map<String, Map<String, String>> getNodesGroupedByCategory() {
        Map<String, Map<String, String>> grouped = new LinkedHashMap<>();

        for (FlowNodeExecutor executor : nodeRegistry.values()) {
            String tag = executor.getCategoryTag();
            String name = executor.getNodeName();
            String nodeType = executor.getNodeType();

            grouped.computeIfAbsent(tag, k -> new LinkedHashMap<>()).put(nodeType, name);
        }

        return grouped;
    }

    public Map<String, NodeCategoryInfo> getNodeCategories() {
        Map<String, NodeCategoryInfo> grouped = new LinkedHashMap<>();

        for (FlowNodeExecutor executor : nodeRegistry.values()) {
            String tag = executor.getCategoryTag();
            String categoryName = executor.getCategoryName();
            String categoryIcon = executor.getCategoryIcon();
            String nodeType = executor.getNodeType();
            String nodeName = executor.getNodeName();

            NodeCategoryInfo info = grouped.computeIfAbsent(tag, k -> new NodeCategoryInfo(tag, categoryName, categoryIcon));
            info.addNode(nodeType, nodeName);
        }

        return grouped;
    }

    public static class NodeCategoryInfo {
        private final String tag;
        private final String name;
        private final String icon;
        private final Map<String, String> nodes = new LinkedHashMap<>();

        public NodeCategoryInfo(String tag, String name, String icon) {
            this.tag = tag;
            this.name = name;
            this.icon = icon;
        }

        public String getTag() {
            return tag;
        }

        public String getName() {
            return name;
        }

        public String getIcon() {
            return icon;
        }

        public Map<String, String> getNodes() {
            return nodes;
        }

        public void addNode(String nodeType, String nodeName) {
            nodes.put(nodeType, nodeName);
        }
    }
}
