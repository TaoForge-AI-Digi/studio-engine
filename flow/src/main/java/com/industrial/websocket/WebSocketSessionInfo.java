package com.industrial.websocket;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * WebSocket会话信息
 */
@Slf4j
@Getter
public class WebSocketSessionInfo {

    private final String sessionId;
    private final String projectId;
    private final Set<String> subscribedVariables = new CopyOnWriteArraySet<>();
    private final long connectTime;
    private volatile long lastActiveTime;
    private final Map<String, Object> sessionData = new ConcurrentHashMap<>();

    public WebSocketSessionInfo(String sessionId, String projectId) {
        this.sessionId = sessionId;
        this.projectId = projectId;
        this.connectTime = System.currentTimeMillis();
        this.lastActiveTime = System.currentTimeMillis();
    }

    public void addSubscription(String variableRef) {
        subscribedVariables.add(variableRef);
        lastActiveTime = System.currentTimeMillis();
    }

    public void removeSubscription(String variableRef) {
        subscribedVariables.remove(variableRef);
        lastActiveTime = System.currentTimeMillis();
    }

    public void addSubscriptions(Collection<String> variableRefs) {
        subscribedVariables.clear();
        subscribedVariables.addAll(variableRefs);
        lastActiveTime = System.currentTimeMillis();
        log.info("[订阅更新] sessionId={}, 用新订阅覆盖旧订阅, 新订阅变量数={}, 变量列表={}", 
                sessionId, variableRefs.size(), variableRefs);
    }

    public void clearSubscriptions() {
        subscribedVariables.clear();
        lastActiveTime = System.currentTimeMillis();
    }

    public int getSubscriptionCount() {
        return subscribedVariables.size();
    }

    public boolean isSubscribed(String variableRef) {
        return subscribedVariables.contains(variableRef);
    }

    public long getDurationSeconds() {
        return (System.currentTimeMillis() - connectTime) / 1000;
    }

    public void updateLastActive() {
        this.lastActiveTime = System.currentTimeMillis();
    }

    public void setData(String key, Object value) {
        sessionData.put(key, value);
    }

    public Object getData(String key) {
        return sessionData.get(key);
    }
}
