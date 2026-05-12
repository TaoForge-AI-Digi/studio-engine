package com.industrial.device.protocol;

import com.industrial.common.ProtocolConstants;
import com.industrial.device.entity.Device;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Modbus 处理器基类
 */
public abstract class AbstractModbusHandler implements ProtocolHandler {

    protected final Logger log;

    protected AbstractModbusHandler(Class<?> clazz) {
        this.log = LoggerFactory.getLogger(clazz);
    }

    protected String getHost(Device device) {
        if (device instanceof com.industrial.device.entity.DeviceModbusTcp d) {
            String ip = d.getConnection().getIp();
            if (ip != null) {
                return ip;
            }
        }
        return null; // 返回null，由调用方使用配置默认值
    }

    protected int getPort(Device device) {
        if (device instanceof com.industrial.device.entity.DeviceModbusTcp d) {
            return d.getConnection().getPort();
        }
        return ProtocolConstants.Modbus.DEFAULT_TCP_PORT;
    }

    protected int getTimeout(Device device) {
        if (device instanceof com.industrial.device.entity.DeviceModbusTcp d) {
            return d.getConnection().getTimeoutMs();
        }
        return ProtocolConstants.DEFAULT_TIMEOUT_MS;
    }

    protected int getUnitId(Device device) {
        if (device instanceof com.industrial.device.entity.DeviceModbusTcp d) {
            return d.getConnection().getUnitId();
        }
        return ProtocolConstants.Modbus.DEFAULT_UNIT_ID;
    }

    protected String getByteOrder(Device device) {
        if (device instanceof com.industrial.device.entity.DeviceModbusTcp d) {
            return d.getConnection().getByteOrder();
        }
        return ProtocolConstants.Modbus.BYTE_ORDER_BIG_ENDIAN;
    }

    protected Map<String, Object> readSingleVariable(Device device, String variableName, 
                                                     int functionCode, String byteOrder) {
        Map<String, Object> result = new HashMap<>();
        result.put("name", variableName);
        result.put("functionCode", functionCode);
        result.put("byteOrder", byteOrder);
        result.put("value", simulateModbusRead(variableName, functionCode));
        result.put("timestamp", System.currentTimeMillis());
        result.put("quality", ProtocolConstants.Quality.GOOD);
        return result;
    }

    protected Object simulateModbusRead(String variableName, int functionCode) {
        Random random = new Random();
        log.debug("模拟Modbus读取: variable={}, functionCode={}", variableName, functionCode);
        
        boolean isBitOperation = isBitFunctionCode(functionCode);
        
        if (isBitOperation) {
            return random.nextBoolean();
        }
        
        return getSimulatedValueByVariableName(variableName, random);
    }

    private boolean isBitFunctionCode(int functionCode) {
        return functionCode == ProtocolConstants.Modbus.FC_READ_COILS ||
               functionCode == ProtocolConstants.Modbus.FC_READ_DISCRETE_INPUTS;
    }

    protected Object getSimulatedValueByVariableName(String variableName, Random random) {
        String lowerName = variableName.toLowerCase();
        
        if (lowerName.contains("temp")) {
            return Math.round((20 + random.nextDouble() * 30) * 100.0) / 100.0;
        }
        if (lowerName.contains("humid")) {
            return Math.round((40 + random.nextDouble() * 40) * 100.0) / 100.0;
        }
        if (lowerName.contains("pressure")) {
            return Math.round((100 + random.nextDouble() * 50) * 100.0) / 100.0;
        }
        if (lowerName.contains("flow")) {
            return Math.round((50 + random.nextDouble() * 30) * 100.0) / 100.0;
        }
        if (lowerName.contains("status") || lowerName.contains("running") || 
            lowerName.contains("switch") || lowerName.contains("on")) {
            return random.nextBoolean();
        }
        if (lowerName.contains("count") || lowerName.contains("num")) {
            return random.nextInt(1000);
        }
        
        return random.nextInt(100);
    }

    protected Map<String, Object> createErrorData(String variableName, String error) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", variableName);
        data.put("value", null);
        data.put("timestamp", System.currentTimeMillis());
        data.put("quality", ProtocolConstants.Quality.BAD);
        data.put("error", error);
        return data;
    }

    protected Map<String, Object> createSuccessData(String variableName, Object value, String type) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", variableName);
        data.put("value", value);
        data.put("type", type);
        data.put("timestamp", System.currentTimeMillis());
        data.put("quality", ProtocolConstants.Quality.GOOD);
        return data;
    }

    protected boolean isValidFunctionCode(int functionCode, boolean isWrite) {
        if (isWrite) {
            return functionCode == 5 || functionCode == 6 || functionCode == 15 || functionCode == 16;
        }
        return functionCode >= 1 && functionCode <= 4;
    }

    protected boolean isValidUnitId(int unitId) {
        return unitId >= ProtocolConstants.Modbus.MIN_UNIT_ID && 
               unitId <= ProtocolConstants.Modbus.MAX_UNIT_ID;
    }
}
