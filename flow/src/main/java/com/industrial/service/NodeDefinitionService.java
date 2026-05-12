package com.industrial.service;

import com.industrial.model.schema.FlowNodeDefinition;
import com.industrial.registry.FlowNodeRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 节点定义服务
 * 负责节点定义的管理和查询
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NodeDefinitionService {

    private final FlowNodeRegistry nodeRegistry;

    public NodeDefinitionResponse getAllNodeDefinitions() {
        Map<String, List<NodeDetailInfo>> nodesByCategory = nodeRegistry.getRegisteredTypes().stream()
                .map(nodeRegistry::getNodeDefinition)
                .filter(def -> def != null)
                .collect(Collectors.groupingBy(
                        FlowNodeDefinition::getCategoryTag,
                        Collectors.mapping(this::toDetailInfo, Collectors.toList())
                ));

        Map<String, NodeCategoryInfo> categories = nodesByCategory.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> {
                            FlowNodeDefinition first = nodeRegistry.getNodeDefinition(
                                    nodeRegistry.getRegisteredTypes().stream()
                                            .filter(t -> nodeRegistry.getNodeDefinition(t).getCategoryTag().equals(e.getKey()))
                                            .findFirst().orElse("")
                            );
                            return new NodeCategoryInfo(
                                    first != null ? first.getCategoryName() : e.getKey(),
                                    first != null ? first.getCategoryIcon() : "",
                                    e.getValue()
                            );
                        }
                ));

        return new NodeDefinitionResponse("2.0.0", categories, nodesByCategory);
    }

    public NodeDefinitionSimpleResponse getSimpleNodeList() {
        Map<String, List<SimpleNodeInfo>> nodesByCategory = nodeRegistry.getRegisteredTypes().stream()
                .map(nodeRegistry::getNodeDefinition)
                .filter(def -> def != null)
                .collect(Collectors.groupingBy(
                        FlowNodeDefinition::getCategoryTag,
                        Collectors.mapping(this::toSimpleInfo, Collectors.toList())
                ));

        Map<String, SimpleCategoryInfo> categories = nodesByCategory.keySet().stream()
                .collect(Collectors.toMap(
                        key -> key,
                        key -> {
                            FlowNodeDefinition first = nodeRegistry.getRegisteredTypes().stream()
                                    .map(nodeRegistry::getNodeDefinition)
                                    .filter(def -> def != null && def.getCategoryTag().equals(key))
                                    .findFirst()
                                    .orElse(null);
                            return new SimpleCategoryInfo(
                                    first != null ? first.getCategoryName() : key,
                                    first != null ? first.getCategoryIcon() : ""
                            );
                        }
                ));

        return new NodeDefinitionSimpleResponse("2.0.0", categories, nodesByCategory);
    }

    public FlowNodeDefinition getNodeDefinition(String nodeType) {
        return nodeRegistry.getNodeDefinition(nodeType);
    }

    public boolean isNodeRegistered(String nodeType) {
        return nodeRegistry.isRegistered(nodeType);
    }

    public int getRegisteredCount() {
        return nodeRegistry.getRegisteredCount();
    }

    private NodeDetailInfo toDetailInfo(FlowNodeDefinition def) {
        return new NodeDetailInfo(
                def.getNodeType(),
                def.getNodeName(),
                def.getDescription(),
                def.getVersion(),
                def.getInputPorts(),
                def.getOutputPorts(),
                def.getOutputVariables(),
                def.getConfigPropertiesGrouped(),
                def.getMaxOutputVariables()
        );
    }

    private SimpleNodeInfo toSimpleInfo(FlowNodeDefinition def) {
        return new SimpleNodeInfo(def.getNodeType(), def.getNodeName(), def.getMaxOutputVariables());
    }

    public record NodeDefinitionResponse(
            String version,
            Map<String, NodeCategoryInfo> categories,
            Map<String, List<NodeDetailInfo>> nodes
    ) {}

    public record NodeDefinitionSimpleResponse(
            String version,
            Map<String, SimpleCategoryInfo> categories,
            Map<String, List<SimpleNodeInfo>> nodes
    ) {}

    public record SimpleCategoryInfo(String name, String icon) {}

    public record NodeCategoryInfo(
            String name,
            String icon,
            List<NodeDetailInfo> nodes
    ) {}

    public record NodeDetailInfo(
            String tag,
            String name,
            String description,
            String version,
            Map<String, FlowNodeDefinition.PortDefinition> inputPorts,
            Map<String, FlowNodeDefinition.PortDefinition> outputPorts,
            List<FlowNodeDefinition.VariableDefinition> outputVariables,
            Map<String, List<FlowNodeDefinition.ConfigProperty>> configPropertiesGrouped,
            int maxOutputVariables
    ) {}

    public record SimpleNodeInfo(String tag, String name, int maxOutputVariables) {}
}
