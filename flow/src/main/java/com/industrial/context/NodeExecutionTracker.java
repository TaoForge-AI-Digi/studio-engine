package com.industrial.context;

import com.industrial.model.FlowNode;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Getter
public class NodeExecutionTracker {

    public enum NodeStatus {
        WAITING, RUNNING, COMPLETED, FAILED, SKIPPED
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    public static class NodeExecutionInfo {
        private Integer seq;
        private String nodeId;
        private String nodeName;
        private NodeStatus status;
        private long startTime;
        private long endTime;
        private Object result;
        private String errorMessage;

        public long getDuration() {
            return endTime > 0 ? endTime - startTime : System.currentTimeMillis() - startTime;
        }
    }

    private final Map<Integer, AtomicInteger> convergenceCounters = new ConcurrentHashMap<>();
    private final Map<Integer, NodeExecutionInfo> executionInfoMap = new ConcurrentHashMap<>();
    private final Map<Integer, List<Integer>> waitingDownstream = new ConcurrentHashMap<>();

    public void initialize(List<FlowNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        executionInfoMap.clear();
        convergenceCounters.clear();
        waitingDownstream.clear();

        for (FlowNode node : nodes) {
            NodeExecutionInfo info = new NodeExecutionInfo(
                node.getSeq(), node.getNodeId(), node.getName(),
                NodeStatus.WAITING, 0, 0, null, null
            );
            executionInfoMap.put(node.getSeq(), info);
            initializeConvergenceCounter(node, nodes);
        }
    }

    private void initializeConvergenceCounter(FlowNode node, List<FlowNode> allNodes) {
        int count = 0;
        for (FlowNode n : allNodes) {
            Map<String, Object> connection = n.getConnection();
            if (connection == null) continue;

            for (Object target : connection.values()) {
                if (target instanceof Integer) {
                    if (((Integer) target).equals(node.getSeq())) count++;
                } else if (target instanceof List) {
                    for (Object t : (List<?>) target) {
                        if (t instanceof Integer && ((Integer) t).equals(node.getSeq())) count++;
                    }
                }
            }
        }

        if (count > 1) {
            convergenceCounters.put(node.getSeq(), new AtomicInteger(count - 1));
            log.debug("节点 {} 有 {} 个上游节点并行汇入，初始汇入计数={}", node.getSeq(), count, count - 1);
        }
    }

    public void markNodeStart(Integer seq) {
        NodeExecutionInfo info = executionInfoMap.get(seq);
        if (info != null) {
            info.setStatus(NodeStatus.RUNNING);
            info.setStartTime(System.currentTimeMillis());
            log.debug("节点开始执行: seq={}", seq);
        }
    }

    public void markNodeComplete(Integer seq, Object result) {
        NodeExecutionInfo info = executionInfoMap.get(seq);
        if (info != null) {
            info.setStatus(NodeStatus.COMPLETED);
            info.setEndTime(System.currentTimeMillis());
            info.setResult(result);
            log.debug("节点执行完成: seq={}, duration={}ms", seq, info.getDuration());
        }
    }

    public void markNodeFailed(Integer seq, String errorMessage) {
        NodeExecutionInfo info = executionInfoMap.get(seq);
        if (info != null) {
            info.setStatus(NodeStatus.FAILED);
            info.setEndTime(System.currentTimeMillis());
            info.setErrorMessage(errorMessage);
            log.debug("节点执行失败: seq={}, error={}", seq, errorMessage);
        }
    }

    public void markNodeSkipped(Integer seq) {
        NodeExecutionInfo info = executionInfoMap.get(seq);
        if (info != null) {
            info.setStatus(NodeStatus.SKIPPED);
            info.setEndTime(System.currentTimeMillis());
            log.debug("节点被跳过: seq={}", seq);
        }
    }

    public boolean isNodeCompleted(Integer seq) {
        NodeExecutionInfo info = executionInfoMap.get(seq);
        return info != null && info.getStatus() == NodeStatus.COMPLETED;
    }

    public boolean isWaitingForConvergence(Integer seq) {
        AtomicInteger counter = convergenceCounters.get(seq);
        return counter != null && counter.get() > 0;
    }

    public int decrementConvergence(Integer seq) {
        AtomicInteger counter = convergenceCounters.get(seq);
        if (counter != null) {
            int remaining = counter.decrementAndGet();
            log.debug("节点汇入计数递减: seq={}, remaining={}", seq, remaining);
            return remaining;
        }
        return 0;
    }

    public NodeExecutionInfo getNodeInfo(Integer seq) {
        return executionInfoMap.get(seq);
    }

    public Collection<NodeExecutionInfo> getAllNodeInfo() {
        return executionInfoMap.values();
    }

    public List<Integer> getCompletedNodes() {
        return executionInfoMap.values().stream()
                .filter(info -> info.getStatus() == NodeStatus.COMPLETED)
                .map(NodeExecutionInfo::getSeq)
                .toList();
    }

    public List<Integer> getFailedNodes() {
        return executionInfoMap.values().stream()
                .filter(info -> info.getStatus() == NodeStatus.FAILED)
                .map(NodeExecutionInfo::getSeq)
                .toList();
    }

    public boolean isAllCompleted() {
        return executionInfoMap.values().stream()
                .allMatch(info -> info.getStatus() == NodeStatus.COMPLETED || info.getStatus() == NodeStatus.SKIPPED);
    }

    public boolean hasFailedNodes() {
        return executionInfoMap.values().stream()
                .anyMatch(info -> info.getStatus() == NodeStatus.FAILED);
    }

    public List<NodeExecutionInfo> getFailedNodeInfo() {
        return executionInfoMap.values().stream()
                .filter(info -> info.getStatus() == NodeStatus.FAILED)
                .toList();
    }
}
