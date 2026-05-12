package com.industrial.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * WebSocket统一配置属性
 * 
 * 各模块WebSocket配置应使用此处的CORS设置
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.websocket")
public class WebSocketProperties {

    /** 允许的来源模式，* 表示允许所有 */
    private String allowedOriginPattern = "*";
}
