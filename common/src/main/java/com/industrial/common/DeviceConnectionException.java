package com.industrial.common;

import com.industrial.common.enums.ResultCode;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 设备连接异常
 */
@Getter
public class DeviceConnectionException extends RuntimeException {
    
    private static final Logger log = LoggerFactory.getLogger(DeviceConnectionException.class);
    
    private final String deviceId;
    private final String protocol;
    private final String errorCode;
    
    public DeviceConnectionException(String deviceId, String protocol, String message) {
        super(message);
        this.deviceId = deviceId;
        this.protocol = protocol;
        this.errorCode = "DEVICE_CONNECTION_FAILED";
        log.error("设备连接失败 - 设备ID: {}, 协议: {}, 消息: {}", deviceId, protocol, message);
    }
    
    public DeviceConnectionException(String deviceId, String protocol, String message, Throwable cause) {
        super(message, cause);
        this.deviceId = deviceId;
        this.protocol = protocol;
        this.errorCode = "DEVICE_CONNECTION_FAILED";
        log.error("设备连接失败 - 设备ID: {}, 协议: {}, 消息: {}", deviceId, protocol, message, cause);
    }
    
    public DeviceConnectionException(ResultCode resultCode, String deviceId, String protocol) {
        super(resultCode.getMessage());
        this.deviceId = deviceId;
        this.protocol = protocol;
        this.errorCode = resultCode.name();
        log.error("设备连接失败 - 设备ID: {}, 协议: {}, 错误码: {}", deviceId, protocol, errorCode);
    }
    
    public static DeviceConnectionException timeout(String deviceId, String protocol, int timeoutMs) {
        return new DeviceConnectionException(
            deviceId, protocol, 
            String.format("连接超时 (超时时间: %dms)", timeoutMs)
        );
    }
    
    public static DeviceConnectionException refused(String deviceId, String protocol) {
        return new DeviceConnectionException(
            deviceId, protocol, 
            "连接被拒绝，请检查设备是否在线"
        );
    }
    
    public static DeviceConnectionException refused(String deviceId, String protocol, String message) {
        return new DeviceConnectionException(
            deviceId, protocol, 
            "连接失败: " + message
        );
    }
    
    public static DeviceConnectionException notConnected(String deviceId, String protocol) {
        return new DeviceConnectionException(
            deviceId, protocol, 
            "设备未连接，请先建立连接"
        );
    }
    
    public static DeviceConnectionException unreachable(String deviceId, String protocol) {
        return new DeviceConnectionException(
            deviceId, protocol, 
            "设备不可达，请检查网络连接"
        );
    }
}
