package com.industrial.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Service
public class NotificationService {

    @Value("${app.flow.notification.enabled:true}")
    private boolean notificationEnabled;

    private final List<NotificationHandler> handlers = new CopyOnWriteArrayList<>();

    public interface NotificationHandler {
        void handle(ErrorNotification notification);
        String getName();
    }

    public record ErrorNotification(
        String projectId,
        String executionId,
        String flowId,
        String nodeSeq,
        String nodeName,
        String targetFlowId,
        String targetFlowName,
        String errorMessage,
        long timestamp
    ) {
        public static ErrorNotification of(Map<String, Object> data, String projectId) {
            return new ErrorNotification(
                projectId,
                getString(data, "executionId"),
                getString(data, "flowId"),
                getString(data, "nodeSeq"),
                getString(data, "nodeName"),
                getString(data, "targetFlowId"),
                getString(data, "targetFlowName"),
                getString(data, "errorMessage"),
                getLong(data, "timestamp", System.currentTimeMillis())
            );
        }

        private static String getString(Map<String, Object> data, String key) {
            Object value = data.get(key);
            return value != null ? String.valueOf(value) : "";
        }

        private static long getLong(Map<String, Object> data, String key, long defaultVal) {
            Object value = data.get(key);
            if (value instanceof Number num) {
                return num.longValue();
            }
            if (value instanceof String str) {
                try {
                    return Long.parseLong(str);
                } catch (NumberFormatException e) {
                    return defaultVal;
                }
            }
            return defaultVal;
        }
    }

    public void registerHandler(NotificationHandler handler) {
        if (handler != null) {
            handlers.add(handler);
            log.info("注册通知处理器: {}", handler.getName());
        }
    }

    public void unregisterHandler(String handlerName) {
        handlers.removeIf(h -> h.getName().equals(handlerName));
        log.info("注销通知处理器: {}", handlerName);
    }

    public void sendErrorNotification(String projectId, Map<String, Object> notificationData) {
        if (!notificationEnabled) {
            log.debug("通知功能已禁用");
            return;
        }

        ErrorNotification notification = ErrorNotification.of(notificationData, projectId);

        log.warn("========== 子流程执行错误通知 ==========\n{}", notification);

        handlers.forEach(handler -> {
            try {
                handler.handle(notification);
            } catch (Exception e) {
                log.error("通知处理器执行失败: handler={}, error={}", handler.getName(), e.getMessage());
            }
        });
    }

    public void sendFlowStatusNotification(String projectId, String flowId, String executionId,
                                          String status, String message) {
        if (!notificationEnabled) {
            return;
        }

        log.info("========== 流程状态通知 ==========\n项目ID: {}\n流程ID: {}\n执行ID: {}\n状态: {}\n消息: {}\n=================================",
            projectId, flowId, executionId, status, message);
    }

    public int getHandlerCount() {
        return handlers.size();
    }

    public boolean isNotificationEnabled() {
        return notificationEnabled;
    }
}
