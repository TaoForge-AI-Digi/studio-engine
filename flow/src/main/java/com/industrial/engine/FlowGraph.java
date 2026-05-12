package com.industrial.engine;

import com.industrial.constant.FlowConstants;
import com.industrial.model.FlowNode;

import java.util.*;
import java.util.stream.Collectors;

public class FlowGraph {

    private final Map<Integer, FlowNode> nodeMap;
    private final Map<Integer, List<Integer>> upstreamMap;
    private final Map<Integer, List<Integer>> downstreamMap;
    private final List<Integer> startNodes;

    public FlowGraph(List<FlowNode> nodes) {
        this.nodeMap = buildNodeMap(nodes);
        this.upstreamMap = buildUpstreamMap(nodes);
        this.downstreamMap = buildDownstreamMap();
        this.startNodes = findStartNodes();
    }

    private Map<Integer, FlowNode> buildNodeMap(List<FlowNode> nodes) {
        return nodes.stream().collect(Collectors.toMap(FlowNode::getSeq, n -> n));
    }

    private Map<Integer, List<Integer>> buildUpstreamMap(List<FlowNode> nodes) {
        Map<Integer, List<Integer>> upstream = new HashMap<>();
        nodes.forEach(n -> upstream.put(n.getSeq(), new ArrayList<>()));

        for (FlowNode node : nodes) {
            Map<String, Object> connection = node.getConnection();
            if (connection == null) continue;

            for (Object targets : connection.values()) {
                for (Integer targetSeq : extractTargets(targets)) {
                    upstream.computeIfAbsent(targetSeq, k -> new ArrayList<>()).add(node.getSeq());
                }
            }
        }
        return upstream;
    }

    private Map<Integer, List<Integer>> buildDownstreamMap() {
        Map<Integer, List<Integer>> downstream = new HashMap<>();
        for (Map.Entry<Integer, List<Integer>> entry : upstreamMap.entrySet()) {
            for (Integer upstream : entry.getValue()) {
                downstream.computeIfAbsent(upstream, k -> new ArrayList<>()).add(entry.getKey());
            }
        }
        return downstream;
    }

    private List<Integer> findStartNodes() {
        return nodeMap.values().stream()
                .filter(node -> "start".equals(node.getNodeId()))
                .map(FlowNode::getSeq)
                .sorted()
                .collect(Collectors.toList());
    }

    public List<Integer> computeDownstream(FlowNode currentNode, Map<Integer, Boolean> conditionResults) {
        Map<String, Object> connection = currentNode.getConnection();

        if (connection == null || connection.isEmpty()) {
            return Collections.emptyList();
        }

        Boolean condResult = conditionResults.get(currentNode.getSeq());
        List<Integer> result = new ArrayList<>();

        for (Map.Entry<String, Object> entry : connection.entrySet()) {
            String port = entry.getKey();
            List<Integer> targets = extractTargets(entry.getValue());

            boolean takePort = switch (port) {
                case FlowConstants.CONNECTION_NORMAL -> true;
                case FlowConstants.CONNECTION_TRUE -> Boolean.TRUE.equals(condResult);
                case FlowConstants.CONNECTION_FALSE -> Boolean.FALSE.equals(condResult);
                default -> false;
            };

            if (takePort) {
                result.addAll(targets);
            }
        }
        return result;
    }

    public List<Integer> getDownstream(int nodeSeq) {
        return downstreamMap.getOrDefault(nodeSeq, Collections.emptyList());
    }

    public List<Integer> getUpstream(int nodeSeq) {
        return upstreamMap.getOrDefault(nodeSeq, Collections.emptyList());
    }

    public FlowNode getNode(int seq) {
        return nodeMap.get(seq);
    }

    private List<Integer> extractTargets(Object targets) {
        if (targets instanceof Integer) {
            return List.of((Integer) targets);
        } else if (targets instanceof List) {
            @SuppressWarnings("unchecked")
            List<Integer> list = (List<Integer>) targets;
            return new ArrayList<>(list);
        }
        return Collections.emptyList();
    }

    public Map<Integer, FlowNode> getNodeMap() {
        return nodeMap;
    }

    public List<Integer> getStartNodes() {
        return startNodes;
    }
}
