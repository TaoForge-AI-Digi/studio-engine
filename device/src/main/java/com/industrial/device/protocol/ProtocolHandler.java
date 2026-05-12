package com.industrial.device.protocol;

import java.util.List;
import java.util.Map;

/**
 * 协议处理接口
 */
public interface ProtocolHandler {
    
    boolean connect();
    void disconnect();
    boolean isConnected();
    Object read(String address, String dataType);
    
    default Object read(String address, String param, String dataType) {
        return read(address, dataType);
    }
    
    default Object readRegisters(String address, int count) {
        Object result = read(address, "INT16");
        if (count == 1) {
            return result instanceof Number n ? n.shortValue() : result;
        }
        if (result instanceof Number n) {
            return new short[] { n.shortValue() };
        }
        return result;
    }
    
    boolean write(String address, Object value, String dataType);
    
    default Map<String, Object> readMultiple(List<String> addresses, List<String> dataTypes) {
        Map<String, Object> results = new java.util.HashMap<>();
        for (int i = 0; i < addresses.size(); i++) {
            String address = addresses.get(i);
            String dataType = i < dataTypes.size() ? dataTypes.get(i) : "INT16";
            results.put(address, read(address, dataType));
        }
        return results;
    }

    String getProtocolType();
    ConnectionTestResult testConnection();

    default String getByteOrder() {
        return "BIG_ENDIAN";
    }

    record ConnectionTestResult(boolean success, String message, long responseTime) {}
}
