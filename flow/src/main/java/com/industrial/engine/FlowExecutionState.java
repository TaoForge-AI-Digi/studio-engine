package com.industrial.engine;

import lombok.Getter;

import java.util.*;

@Getter
public class FlowExecutionState {

    private final Set<Integer> activatedNodes = new HashSet<>();
    private final Set<Integer> completedNodes = new HashSet<>();
    private final Map<Integer, Integer> remainingDependencies = new HashMap<>();
    private final Map<Integer, Boolean> conditionResults = new HashMap<>();
    private final List<Integer> executionOrder = new ArrayList<>();
    private final Queue<Integer> readyQueue = new LinkedList<>();

    public void initStartNodes(List<Integer> startNodes) {
        for (Integer seq : startNodes) {
            activatedNodes.add(seq);
            remainingDependencies.put(seq, 0);
            readyQueue.offer(seq);
        }
    }

    public void completeNode(int nodeSeq) {
        completedNodes.add(nodeSeq);
        executionOrder.add(nodeSeq);
    }

    public void recordConditionResult(int nodeSeq, boolean result) {
        conditionResults.put(nodeSeq, result);
    }

    public int activateNode(int targetSeq, List<Integer> allUpstreams) {
        int remaining;
        if (activatedNodes.contains(targetSeq)) {
            remaining = remainingDependencies.get(targetSeq) - 1;
        } else {
            activatedNodes.add(targetSeq);
            remaining = countRemainingUpstreams(allUpstreams);
        }
        remainingDependencies.put(targetSeq, remaining);
        return remaining;
    }

    private int countRemainingUpstreams(List<Integer> upstreams) {
        int count = 0;
        for (Integer upstream : upstreams) {
            if (activatedNodes.contains(upstream) && !completedNodes.contains(upstream)) {
                count++;
            }
        }
        return count;
    }

    public boolean isComplete() {
        return activatedNodes.isEmpty() || readyQueue.isEmpty();
    }

    public String getExecutionPath(FlowGraph graph) {
        StringBuilder sb = new StringBuilder();
        for (Integer seq : executionOrder) {
            var node = graph.getNode(seq);
            sb.append(seq).append("[").append(node != null ? node.getNodeId() : "?").append("]->");
        }
        return sb.toString();
    }

    public List<Integer> getSkippedNodes(List<Integer> allNodes) {
        return allNodes.stream().filter(seq -> !completedNodes.contains(seq)).toList();
    }
}
