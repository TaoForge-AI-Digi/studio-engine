package com.industrial.device.websocket;

import com.industrial.device.entity.Device;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 设备状态事件
 */
@Data
@AllArgsConstructor
public class DeviceStatusEvent {
    private String deviceId;
    private boolean online;
}
