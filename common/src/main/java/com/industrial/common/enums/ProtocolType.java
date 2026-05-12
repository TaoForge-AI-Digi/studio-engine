package com.industrial.common.enums;

/**
 * 设备协议类型枚举
 */
public enum ProtocolType {
    
    MODBUS_TCP("modbus_tcp", "Modbus TCP"),
    MODBUS_RTU("modbus_rtu", "Modbus RTU"),
    MQTT("mqtt", "MQTT"),
    HTTP("http", "HTTP"),
    TCP("tcp", "TCP"),
    OPC_UA("opc_ua", "OPC UA"),
    WEBSOCKET("websocket", "WebSocket");
    
    private final String code;
    private final String description;
    
    ProtocolType(String code, String description) {
        this.code = code;
        this.description = description;
    }
    
    public String getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static ProtocolType getByCode(String code) {
        for (ProtocolType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return null;
    }
}
