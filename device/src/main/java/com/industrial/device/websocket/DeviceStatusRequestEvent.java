package com.industrial.device.websocket;

import lombok.Getter;
import org.springframework.web.socket.WebSocketSession;

/**
 * 设备状态请求事件
 */
@Getter
public class DeviceStatusRequestEvent {
    
    private final Object source;
    private final WebSocketSession session;
    
    public DeviceStatusRequestEvent(Object source, WebSocketSession session) {
        this.source = source;
        this.session = session;
    }
}
