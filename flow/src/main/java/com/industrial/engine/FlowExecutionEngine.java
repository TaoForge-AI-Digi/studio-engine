package com.industrial.engine;

import com.industrial.config.FlowEngineConfig;
import com.industrial.constant.FlowConstants;
import com.industrial.context.FlowExecutionContext;
import com.industrial.context.FlowExecutionRecorder;
import com.industrial.context.NodeExecutionTracker;
import com.industrial.model.FlowDefinition;
import com.industrial.model.FlowNode;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.registry.FlowNodeRegistry;
import com.industrial.service.FlowService;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;

@Slf4j
@Component
public class FlowExecutionEngine {

    private final FlowNodeRegistry nodeRegistry;
    private final FlowService flowService;
    private final SubscriptionPusher subscriptionPusher;
    private final FlowEngineConfig config;
    private final ExecutorService executorService;
    private final Map<String, FlowExecutionContext> runningFlows = new ConcurrentHashMap<>();

    public FlowExecutionEngine(FlowNodeRegistry nodeRegistry,
                               FlowService flowService,
                               SubscriptionPusher subscriptionPusher,
                               FlowEngineConfig config) {
        this.nodeRegistry = nodeRegistry;
        this.flowService = flowService;
        this.subscriptionPusher = subscriptionPusher;
        this.config = config;

        this.executorService = new ThreadPoolExecutor(
            config.getExecutorCorePoolSize(),
            config.getExecutorMaxPoolSize(),
            config.getExecutorKeepAliveSeconds(),
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(config.getExecutorQueueCapacity()),
            r -> {
                Thread t = new Thread(r);
                t.setName("flow-executor-" + t.getId());
                t.setDaemon(true);
                return t;
            }
        );
    }

    @PreDestroy
    public void shutdown() {
        log.info("关闭流程执行引擎...");
        runningFlows.values().forEach(ctx -> ctx.markCancelled());
        runningFlows.clear();

        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                log.warn("执行引擎未能在规定时间内关闭，强制停止...");
                executorService.shutdownNow();
                if (!executorService.awaitTermination(10, TimeUnit.SECONDS)) {
                    log.error("执行引擎停止失败，仍有任务在运行");
                }
            }
        } catch (InterruptedException e) {
            log.warn("执行引擎关闭被中断");
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("流程执行引擎已关闭");
    }

    public FlowExecutionContext executeAsync(String projectId, String flowId,
                                            String triggerType, Map<String, Object> inputs,
                                            List<String> callChain,
                                            Runnable completionCallback) {
        FlowDefinition definition = flowService.getFlow(projectId, flowId);
        FlowExecutionContext context = createContext(projectId, flowId, definition, triggerType, inputs, callChain);

        if (completionCallback != null) {
            context.setCompletionCallback(completionCallback);
        }

        CompletableFuture.runAsync(() -> executeInternal(context), executorService)
                .exceptionally(ex -> {
                    handleExecutionError(context, ex);
                    return null;
                });

        return context;
    }

    public FlowExecutionContext executeSync(String projectId, String flowId,
                                           String triggerType, Map<String, Object> inputs,
                                           List<String> callChain) {
        FlowDefinition definition = flowService.getFlow(projectId, flowId);
        FlowExecutionContext context = createContext(projectId, flowId, definition, triggerType, inputs, callChain);

        try {
            executeInternal(context);
        } catch (Exception e) {
            handleExecutionError(context, e);
        } finally {
            runningFlows.remove(getRunningKey(projectId, flowId));
        }
        return context;
    }

    public FlowExecutionContext executeSyncWithParent(String projectId, String flowId,
                                                     String triggerType, Map<String, Object> inputs,
                                                     List<String> callChain,
                                                     FlowExecutionContext parentContext) {
        FlowDefinition definition = flowService.getFlow(projectId, flowId);
        FlowExecutionContext context = createContext(projectId, flowId, definition, triggerType, inputs, callChain);

        if (parentContext != null) {
            context.setParentContext(parentContext);
            log.debug("[父子上下文关联] childFlowId={}, parentFlowId={}",
                    flowId, parentContext.getFlowId());
        }

        try {
            executeInternal(context);
        } catch (Exception e) {
            handleExecutionError(context, e);
        } finally {
            runningFlows.remove(getRunningKey(projectId, flowId));
        }
        return context;
    }

    private FlowExecutionContext createContext(String projectId, String flowId,
                                                FlowDefinition definition, String triggerType,
                                                Map<String, Object> inputs,
                                                List<String> callChain) {
        FlowExecutionContext context = new FlowExecutionContext(projectId, flowId, definition, triggerType, inputs, callChain);
        runningFlows.put(getRunningKey(projectId, flowId), context);
        return context;
    }

    private void handleExecutionError(FlowExecutionContext context, Throwable ex) {
        log.error("流程执行异常: executionId={}, error={}", context.getExecutionId(), ex.getMessage());
        context.markFailed(ex.getMessage());
        runningFlows.remove(getRunningKey(context.getProjectId(), context.getFlowId()));
    }

    private void executeInternal(FlowExecutionContext context) {
        List<FlowNode> nodes = context.getFlowDefinition().getNodes();

        if (nodes == null || nodes.isEmpty()) {
            throw com.industrial.common.exception.FlowException.noNodes(context.getFlowId(), context.getProjectId());
        }

        FlowGraph graph = new FlowGraph(nodes);
        FlowExecutionState state = new FlowExecutionState();
        NodeExecutionTracker tracker = context.getNodeTracker();
        FlowExecutionRecorder recorder = new FlowExecutionRecorder(context, config.getExecutionRecordPath());

        recorder.recordFlowStart();
        state.initStartNodes(graph.getStartNodes());

        log.info("流程开始执行: flowId={}, 起始节点数={}, 总节点数={}",
                context.getFlowId(), state.getReadyQueue().size(), nodes.size());

        try {
            executeNodes(context, graph, state, tracker, recorder);
        } catch (Exception e) {
            FlowNode failedNode = graph.getNode(context.getCurrentNodeSeq());
            handleNodeError(context, e, tracker, recorder, failedNode);
        } finally {
            finishExecution(context, graph, state, tracker, recorder);
        }
    }

    private void executeNodes(FlowExecutionContext context, FlowGraph graph,
                               FlowExecutionState state, NodeExecutionTracker tracker,
                               FlowExecutionRecorder recorder) {
        while (!state.isComplete() && context.isRunning() && !context.isFailed()) {
            Integer nodeSeq = state.getReadyQueue().poll();
            if (nodeSeq == null) break;

            FlowNode node = graph.getNode(nodeSeq);
            if (node == null) continue;

            executeNode(context, graph, state, tracker, recorder, nodeSeq, node);
        }
    }

    private void executeNode(FlowExecutionContext context, FlowGraph graph,
                              FlowExecutionState state, NodeExecutionTracker tracker,
                              FlowExecutionRecorder recorder, Integer nodeSeq, FlowNode node) {
        log.debug("节点开始执行: seq={}, nodeId={}", nodeSeq, node.getNodeId());

        tracker.markNodeStart(nodeSeq);
        context.setCurrentNode(nodeSeq);

        try {
            FlowNodeExecutor executor = nodeRegistry.getNode(node.getNodeId());
            if (executor == null) {
                throw com.industrial.exception.NodeNotRegisteredException.of(
                    node.getNodeId(), context.getFlowId(), nodeSeq);
            }

            executor.execute(context);
            completeNode(context, graph, state, tracker, recorder, nodeSeq, node);

        } catch (Exception e) {
            log.error("节点执行失败: seq={}, nodeId={}, error={}", nodeSeq, node.getNodeId(), e.getMessage());
            handleNodeError(context, e, tracker, recorder, node);
        }
    }

    private void completeNode(FlowExecutionContext context, FlowGraph graph,
                               FlowExecutionState state, NodeExecutionTracker tracker,
                               FlowExecutionRecorder recorder, Integer nodeSeq, FlowNode node) {
        tracker.markNodeComplete(nodeSeq, null);
        state.completeNode(nodeSeq);

        recorder.recordNodeComplete(node,
                node.getOutputs() != null ?
                    context.getVariableCache().getNodeVariables(context.getFlowId(), nodeSeq) : null,
                context.getLastOutputPort());

        if (FlowConstants.NODE_TYPE_IF.equals(node.getNodeId())) {
            Boolean result = (Boolean) context.getTag("lastConditionResult");
            state.recordConditionResult(nodeSeq, Boolean.TRUE.equals(result));
        }

        subscriptionPusher.pushIfNeeded(context, node);
        activateDownstreamNodes(context, graph, state, nodeSeq, node);
    }

    private void activateDownstreamNodes(FlowExecutionContext context, FlowGraph graph,
                                         FlowExecutionState state, int nodeSeq, FlowNode node) {
        List<Integer> downstream = graph.computeDownstream(node, state.getConditionResults());
        log.debug("下游节点: seq={} -> {}", nodeSeq, downstream);

        for (Integer targetSeq : downstream) {
            List<Integer> allUpstreams = graph.getUpstream(targetSeq);
            int remaining = state.activateNode(targetSeq, allUpstreams);

            if (remaining == 0) {
                state.getReadyQueue().offer(targetSeq);
            }
        }
    }

    private void handleNodeError(FlowExecutionContext context, Exception e,
                                 NodeExecutionTracker tracker, FlowExecutionRecorder recorder, FlowNode node) {
        tracker.markNodeFailed(context.getCurrentNodeSeq(), e.getMessage());
        recorder.recordNodeFailed(node, e.getMessage());
        context.markFailed(e.getMessage());
    }

    private void finishExecution(FlowExecutionContext context, FlowGraph graph,
                                  FlowExecutionState state, NodeExecutionTracker tracker,
                                  FlowExecutionRecorder recorder) {
        if (tracker.hasFailedNodes()) {
            context.markFailed("流程执行失败");
            recorder.recordFlowEnd("FAILED",
                    new ArrayList<>(state.getCompletedNodes()),
                    "存在执行失败的节点");
        } else {
            context.markSuccess(new ArrayList<>(state.getCompletedNodes()));
            recorder.recordFlowEnd("SUCCESS",
                    new ArrayList<>(state.getCompletedNodes()),
                    null);
            logNodeExecutionOrder(context, tracker);
        }

        runningFlows.remove(getRunningKey(context.getProjectId(), context.getFlowId()));

        try {
            recorder.saveToFile();
        } catch (Exception e) {
            log.error("保存执行记录失败: {}", e.getMessage());
        }

        context.invokeCompletionCallback();
    }

    private String getRunningKey(String projectId, String flowId) {
        return projectId + "_" + flowId;
    }

    private void logNodeExecutionOrder(FlowExecutionContext context, NodeExecutionTracker tracker) {
        List<NodeExecutionTracker.NodeExecutionInfo> completedNodes = tracker.getAllNodeInfo().stream()
                .filter(info -> info.getStatus() == NodeExecutionTracker.NodeStatus.COMPLETED)
                .sorted(Comparator.comparingLong(NodeExecutionTracker.NodeExecutionInfo::getStartTime))
                .toList();

        if (completedNodes.isEmpty()) {
            return;
        }

        StringBuilder orderLog = new StringBuilder();
        orderLog.append("节点执行顺序: [");

        for (int i = 0; i < completedNodes.size(); i++) {
            NodeExecutionTracker.NodeExecutionInfo info = completedNodes.get(i);
            if (i > 0) {
                orderLog.append(" -> ");
            }
            orderLog.append(String.format("【%d】%s(%s)",
                    info.getSeq(),
                    info.getNodeName() != null ? info.getNodeName() : info.getNodeId(),
                    info.getDuration() + "ms"));
        }
        orderLog.append("]");

        log.info("流程执行成功 - {}", orderLog);
    }

    public FlowExecutionContext getRunningFlow(String projectId, String flowId) {
        return runningFlows.get(getRunningKey(projectId, flowId));
    }

    public List<FlowExecutionContext> getProjectRunningFlows(String projectId) {
        return runningFlows.values().stream()
                .filter(ctx -> ctx.getProjectId().equals(projectId))
                .toList();
    }

    public boolean stopFlow(String projectId, String flowId) {
        FlowExecutionContext context = runningFlows.get(getRunningKey(projectId, flowId));
        if (context != null) {
            context.markCancelled();
            runningFlows.remove(getRunningKey(projectId, flowId));
            return true;
        }
        return false;
    }
}
