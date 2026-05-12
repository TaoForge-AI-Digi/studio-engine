package com.industrial.websocket;

import com.alibaba.fastjson2.JSON;
import com.industrial.context.FlowExecutionContext;
import com.industrial.engine.FlowExecutionEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 流程WebSocket处理器
 * 处理前端的WebSocket连接和消息
 * 
 * 消息格式：
 * 1. 连接：ws://host/api/flow/ws/{projectId}
 * 2. 订阅：{"type":"subscribe","variables":["flowId:1:temp","flowId:2:result"]}
 * 3. 取消订阅：{"type":"unsubscribe","variables":["flowId:1:temp"]}
 * 4. 心跳：{"type":"ping"}
 * 
 * 推送格式：
 * {"type":"variable_update","projectId":"xxx","timestamp":xxx,"values":{"flowId:1:temp":25.5}}
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FlowWebSocketHandler extends TextWebSocketHandler {

    private final FlowSubscriptionManager subscriptionManager;
    private final FlowExecutionEngine executionEngine;

    /**
     * WebSocket会话映射
     * key: projectId, value: session列表
     */
    private final Map<String, Set<WebSocketSession>> projectWebSocketSessions = new ConcurrentHashMap<>();

    /**
     * 消息类型常量
     */
    private static final String TYPE_SUBSCRIBE = "subscribe";
    private static final String TYPE_UNSUBSCRIBE = "unsubscribe";
    private static final String TYPE_PING = "ping";
    private static final String TYPE_EXECUTE_FLOW = "execute_flow";

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String uri = session.getUri().toString();
        String projectId = extractProjectId(uri);

        if (projectId == null) {
            log.warn("WebSocket连接缺少projectId参数: {}", uri);
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        // 添加到项目会话
        projectWebSocketSessions.computeIfAbsent(projectId, k -> ConcurrentHashMap.newKeySet())
                .add(session);

        // 添加到订阅管理器
        String sessionId = session.getId();
        subscriptionManager.addSession(sessionId, projectId);

        // 发送连接成功消息
        Map<String, Object> response = new HashMap<>();
        response.put("type", "connected");
        response.put("sessionId", sessionId);
        response.put("projectId", projectId);
        response.put("timestamp", System.currentTimeMillis());
        sendMessage(session, response);

        log.info("WebSocket连接已建立: sessionId={}, projectId={}", sessionId, projectId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        log.debug("收到WebSocket消息: sessionId={}, payload={}", session.getId(), payload);

        try {
            Map<String, Object> request = JSON.parseObject(payload);
            String type = (String) request.get("type");

            if (type == null) {
                sendError(session, "缺少type字段");
                return;
            }

            switch (type) {
                case TYPE_SUBSCRIBE:
                    handleSubscribe(session, request);
                    break;
                case TYPE_UNSUBSCRIBE:
                    handleUnsubscribe(session, request);
                    break;
                case TYPE_PING:
                    handlePing(session);
                    break;
                case TYPE_EXECUTE_FLOW:
                    handleExecuteFlow(session, request);
                    break;
                default:
                    sendError(session, "未知的消息类型: " + type);
            }

        } catch (Exception e) {
            log.error("处理WebSocket消息异常: sessionId={}, error={}", session.getId(), e.getMessage());
            sendError(session, "消息解析失败: " + e.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String sessionId = session.getId();

        // 从所有项目会话中移除
        for (Set<WebSocketSession> sessions : projectWebSocketSessions.values()) {
            sessions.remove(session);
        }

        // 从订阅管理器移除
        subscriptionManager.removeSession(sessionId);

        log.info("WebSocket连接已关闭: sessionId={}, status={}", sessionId, status);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket传输错误: sessionId={}, error={}", session.getId(), exception.getMessage());
        afterConnectionClosed(session, CloseStatus.SERVER_ERROR);
    }

    /**
     * 处理订阅请求
     */
    @SuppressWarnings("unchecked")
    private void handleSubscribe(WebSocketSession session, Map<String, Object> request) {
        List<String> variables = (List<String>) request.get("variables");
        if (variables == null || variables.isEmpty()) {
            sendError(session, "缺少variables字段");
            return;
        }

        subscriptionManager.subscribe(session.getId(), variables);

        Map<String, Object> response = new HashMap<>();
        response.put("type", "subscribed");
        response.put("variables", variables);
        response.put("timestamp", System.currentTimeMillis());
        sendMessage(session, response);

        log.debug("订阅成功: sessionId={}, variables={}", session.getId(), variables);
    }

    /**
     * 处理取消订阅请求
     */
    @SuppressWarnings("unchecked")
    private void handleUnsubscribe(WebSocketSession session, Map<String, Object> request) {
        List<String> variables = (List<String>) request.get("variables");
        if (variables == null || variables.isEmpty()) {
            sendError(session, "缺少variables字段");
            return;
        }

        subscriptionManager.unsubscribe(session.getId(), variables);

        Map<String, Object> response = new HashMap<>();
        response.put("type", "unsubscribed");
        response.put("variables", variables);
        response.put("timestamp", System.currentTimeMillis());
        sendMessage(session, response);

        log.debug("取消订阅成功: sessionId={}, variables={}", session.getId(), variables);
    }

    /**
     * 处理心跳请求
     */
    private void handlePing(WebSocketSession session) {
        Map<String, Object> response = new HashMap<>();
        response.put("type", "pong");
        response.put("timestamp", System.currentTimeMillis());
        sendMessage(session, response);
    }

    /**
     * 处理执行流程请求
     */
    @SuppressWarnings("unchecked")
    private void handleExecuteFlow(WebSocketSession session, Map<String, Object> request) {
        String flowId = (String) request.get("flowId");
        String projectId = (String) request.get("projectId");
        String triggerType = (String) request.getOrDefault("triggerType", "trigger");
        Map<String, Object> inputs = (Map<String, Object>) request.get("inputs");

        if (flowId == null || projectId == null) {
            sendError(session, "缺少flowId或projectId");
            return;
        }

        try {
            FlowExecutionContext context = executionEngine.executeAsync(projectId, flowId, triggerType, inputs, null, null);

            Map<String, Object> response = new HashMap<>();
            response.put("type", "flow_started");
            response.put("executionId", context.getExecutionId());
            response.put("flowId", flowId);
            response.put("projectId", projectId);
            response.put("timestamp", System.currentTimeMillis());
            sendMessage(session, response);

            log.info("流程启动成功: executionId={}, projectId={}, flowId={}", 
                    context.getExecutionId(), projectId, flowId);

        } catch (Exception e) {
            log.error("流程启动失败: projectId={}, flowId={}, error={}", projectId, flowId, e.getMessage());
            sendError(session, "流程启动失败: " + e.getMessage());
        }
    }

    /**
     * 提取projectId
     */
    private String extractProjectId(String uri) {
        // 格式: /api/flow/ws/{projectId} 或 /flow/ws/{projectId}
        if (uri == null) {
            return null;
        }
        // 匹配最后一个路径段
        int lastSlash = uri.lastIndexOf('/');
        if (lastSlash > 0 && lastSlash < uri.length() - 1) {
            String projectId = uri.substring(lastSlash + 1);
            // 移除可能的查询参数
            int queryIndex = projectId.indexOf('?');
            if (queryIndex > 0) {
                projectId = projectId.substring(0, queryIndex);
            }
            return projectId;
        }
        return null;
    }

    /**
     * 发送消息
     */
    private void sendMessage(WebSocketSession session, Map<String, Object> message) {
        try {
            String json = JSON.toJSONString(message);
            session.sendMessage(new TextMessage(json));
        } catch (IOException e) {
            log.error("发送WebSocket消息失败: sessionId={}, error={}", session.getId(), e.getMessage());
        }
    }

    /**
     * 发送错误消息
     */
    private void sendError(WebSocketSession session, String errorMessage) {
        Map<String, Object> response = new HashMap<>();
        response.put("type", "error");
        response.put("message", errorMessage);
        response.put("timestamp", System.currentTimeMillis());
        sendMessage(session, response);
    }

    /**
     * 广播消息到指定项目
     */
    public void broadcastToProject(String projectId, Map<String, Object> message) {
        Set<WebSocketSession> sessions = projectWebSocketSessions.get(projectId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }

        String json = JSON.toJSONString(message);
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(json));
                } catch (IOException e) {
                    log.error("广播消息失败: sessionId={}, error={}", session.getId(), e.getMessage());
                }
            }
        }
    }

    /**
     * 推送变量更新
     */
    public void pushVariableUpdate(String projectId, Map<String, Object> values) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "variable_update");
        message.put("projectId", projectId);
        message.put("timestamp", System.currentTimeMillis());
        message.put("values", values);

        broadcastToProject(projectId, message);
    }

    /**
     * 获取项目连接数
     */
    public int getProjectConnectionCount(String projectId) {
        Set<WebSocketSession> sessions = projectWebSocketSessions.get(projectId);
        return sessions != null ? sessions.size() : 0;
    }

    /**
     * 获取总连接数
     */
    public int getTotalConnectionCount() {
        return projectWebSocketSessions.values().stream()
                .mapToInt(Set::size)
                .sum();
    }
}
