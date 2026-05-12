package com.industrial.websocket;

import com.industrial.config.FlowEngineConfig;
import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class FlowSubscriptionManager {

    private final FlowEngineConfig config;
    private final FlowWebSocketHandler webSocketHandler;

    private final Map<String, WebSocketSessionInfo> sessions = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> projectSessions = new ConcurrentHashMap<>();
    private final BlockingQueue<PushTask> pushQueue = new LinkedBlockingQueue<>();
    private final ExecutorService pushExecutor = Executors.newFixedThreadPool(2);
    private final AtomicInteger pushSequence = new AtomicInteger(0);

    public FlowSubscriptionManager(FlowEngineConfig config, @Lazy FlowWebSocketHandler webSocketHandler) {
        this.config = config;
        this.webSocketHandler = webSocketHandler;
    }

    @Data
    @AllArgsConstructor
    private static class PushTask {
        private String projectId;
        private Map<String, Object> values;
        private int sequence;
    }

    @PostConstruct
    public void init() {
        for (int i = 0; i < 2; i++) {
            pushExecutor.submit(this::processPushQueue);
        }
        log.info("订阅管理器初始化完成");
    }

    private void processPushQueue() {
        Thread.currentThread().setName("push-processor-" + Thread.currentThread().getId());
        while (!Thread.currentThread().isInterrupted()) {
            try {
                PushTask task = pushQueue.poll(100, TimeUnit.MILLISECONDS);
                if (task != null) {
                    doPush(task.getProjectId(), task.getValues());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("处理推送任务异常: {}", e.getMessage());
            }
        }
    }

    public WebSocketSessionInfo addSession(String sessionId, String projectId) {
        WebSocketSessionInfo sessionInfo = new WebSocketSessionInfo(sessionId, projectId);
        sessions.put(sessionId, sessionInfo);
        projectSessions.computeIfAbsent(projectId, k -> ConcurrentHashMap.newKeySet()).add(sessionId);
        log.info("WebSocket会话建立: sessionId={}, projectId={}", sessionId, projectId);
        return sessionInfo;
    }

    public void removeSession(String sessionId) {
        WebSocketSessionInfo info = sessions.remove(sessionId);
        if (info != null) {
            String projectId = info.getProjectId();
            Set<String> projectSessionSet = projectSessions.get(projectId);
            if (projectSessionSet != null) {
                projectSessionSet.remove(sessionId);
                if (projectSessionSet.isEmpty()) {
                    projectSessions.remove(projectId);
                }
            }
            log.info("WebSocket会话断开: sessionId={}, projectId={}", sessionId, projectId);
        }
    }

    public void subscribe(String sessionId, List<String> variableRefs) {
        WebSocketSessionInfo info = sessions.get(sessionId);
        if (info != null) {
            info.addSubscriptions(variableRefs);
            log.info("[前端订阅] sessionId={}, 订阅变量数={}, 变量列表={}", 
                    sessionId, variableRefs.size(), variableRefs);
        }
    }

    public void unsubscribe(String sessionId, List<String> variableRefs) {
        WebSocketSessionInfo info = sessions.get(sessionId);
        if (info != null) {
            variableRefs.forEach(info::removeSubscription);
            log.info("[取消订阅] sessionId={}, 取消变量数={}, 变量列表={}", 
                    sessionId, variableRefs.size(), variableRefs);
        }
    }

    public void clearSubscriptions(String sessionId) {
        WebSocketSessionInfo info = sessions.get(sessionId);
        if (info != null) {
            info.clearSubscriptions();
            log.debug("清除会话订阅: sessionId={}", sessionId);
        }
    }

    public Set<String> getSubscribedVariables(String projectId) {
        Set<String> sessionIds = projectSessions.get(projectId);
        if (sessionIds == null || sessionIds.isEmpty()) {
            return Collections.emptySet();
        }

        Set<String> variables = new HashSet<>();
        for (String sessionId : sessionIds) {
            WebSocketSessionInfo info = sessions.get(sessionId);
            if (info != null) {
                variables.addAll(info.getSubscribedVariables());
            }
        }

        log.info("[前端订阅列表] projectId={}, 订阅变量数={}, 变量列表={}", 
                projectId, variables.size(), variables);
        return variables;
    }

    public void pushValues(String projectId, Map<String, Object> values) {
        int seq = pushSequence.incrementAndGet();
        log.info("[入队推送] projectId={}, 变量数={}, 队列大小={}", 
                projectId, values.size(), pushQueue.size());
        pushQueue.offer(new PushTask(projectId, values, seq));
    }

    public void pushValuesSync(String projectId, Map<String, Object> values) {
        doPush(projectId, values);
    }

    private void doPush(String projectId, Map<String, Object> values) {
        if (values == null || values.isEmpty()) {
            return;
        }

        log.info("[WebSocket推送开始] projectId={}, 变量数={}, 变量={}", 
                projectId, values.size(), values);

        if (webSocketHandler != null) {
            webSocketHandler.pushVariableUpdate(projectId, values);
            log.info("[WebSocket推送完成] projectId={}", projectId);
        } else {
            log.warn("[WebSocket推送跳过] projectId={}, WebSocketHandler未初始化", projectId);
        }
    }

    public WebSocketSessionInfo getSession(String sessionId) {
        return sessions.get(sessionId);
    }

    public List<WebSocketSessionInfo> getProjectSessions(String projectId) {
        Set<String> sessionIds = projectSessions.get(projectId);
        if (sessionIds == null) {
            return Collections.emptyList();
        }
        return sessionIds.stream()
                .map(sessions::get)
                .filter(Objects::nonNull)
                .toList();
    }

    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalSessions", sessions.size());
        stats.put("totalProjects", projectSessions.size());
        stats.put("totalSubscriptions", sessions.values().stream()
                .mapToInt(WebSocketSessionInfo::getSubscriptionCount).sum());
        stats.put("pendingPushTasks", pushQueue.size());
        return stats;
    }

    public int getTotalConnectionCount() {
        return sessions.size();
    }

    public void shutdown() {
        pushExecutor.shutdownNow();
        sessions.clear();
        projectSessions.clear();
        log.info("订阅管理器已关闭");
    }
}
