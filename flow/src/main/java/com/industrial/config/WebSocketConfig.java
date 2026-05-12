package com.industrial.config;


import com.industrial.common.config.WebSocketProperties;
import com.industrial.websocket.FlowWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket配置
 * 配置WebSocket的端点和处理器
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final FlowWebSocketHandler flowWebSocketHandler;
    private final WebSocketProperties webSocketProperties;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(flowWebSocketHandler, "subscribe/{projectId}")
                .setAllowedOriginPatterns(webSocketProperties.getAllowedOriginPattern());
    }
}
