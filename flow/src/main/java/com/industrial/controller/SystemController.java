package com.industrial.controller;

import com.industrial.common.AjaxResult;
import com.industrial.registry.FlowNodeRegistry;
import com.industrial.websocket.FlowSubscriptionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 系统API控制器
 */
@RestController
@RequestMapping("")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SystemController {

    private final FlowNodeRegistry nodeRegistry;
    private final FlowSubscriptionManager subscriptionManager;

    /**
     * 系统状态
     */
    @GetMapping("/status")
    public AjaxResult<Map<String, Object>> status() {
        return AjaxResult.success(Map.of(
            "status", "running",
            "timestamp", System.currentTimeMillis(),
            "nodes", nodeRegistry.getRegisteredCount(),
            "wsConnections", subscriptionManager.getTotalConnectionCount()
        ));
    }

    /**
     * 已注册节点列表
     */
    @GetMapping("/nodes")
    public AjaxResult<Map<String, Object>> nodes() {
        return AjaxResult.success(Map.of("nodes", nodeRegistry.getRegisteredTypes()));
    }

    /**
     * 节点注册摘要
     */
    @GetMapping("/nodes/summary")
    public AjaxResult<Map<String, Object>> summary() {
        return AjaxResult.success(Map.of("summary", nodeRegistry.getStatusSummary()));
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public AjaxResult<Map<String, Object>> health() {
        return AjaxResult.success(Map.of("status", "UP", "timestamp", System.currentTimeMillis()));
    }
}
