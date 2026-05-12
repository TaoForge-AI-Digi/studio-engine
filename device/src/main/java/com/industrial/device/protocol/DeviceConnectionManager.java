package com.industrial.device.protocol;

import com.industrial.device.entity.*;
import com.industrial.device.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 设备连接管理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceConnectionManager {

    private final Map<String, ProtocolHandler> connections = new ConcurrentHashMap<>();
    private final DeviceRepository deviceRepository;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);

    public ProtocolHandler getConnection(Device device) {
        String deviceId = device.getId();

        ProtocolHandler handler = connections.get(deviceId);
        if (handler != null && handler.isConnected()) {
            return handler;
        }

        ProtocolHandler newHandler = createHandler(device);
        if (newHandler.connect()) {
            connections.put(deviceId, newHandler);
            log.info("设备已连接: id={}, protocol={}", deviceId, device.getProtocol());
            return newHandler;
        }

        throw new RuntimeException("Failed to connect to device: " + deviceId);
    }

    public ProtocolHandler getConnectedHandler(String deviceId) {
        ProtocolHandler handler = connections.get(deviceId);
        if (handler != null && handler.isConnected()) {
            return handler;
        }
        return null;
    }

    public boolean connectDevice(Device device) {
        try {
            ProtocolHandler handler = getConnection(device);
            return handler != null && handler.isConnected();
        } catch (Exception e) {
            log.error("连接设备失败: id={}", device.getId(), e);
            return false;
        }
    }

    public void disconnectDevice(String deviceId) {
        ProtocolHandler handler = connections.remove(deviceId);
        if (handler != null) {
            handler.disconnect();
            log.info("设备已断开: id={}", deviceId);
        }
    }

    public void disconnectAll() {
        connections.forEach((deviceId, handler) -> {
            handler.disconnect();
            log.info("设备已断开: id={}", deviceId);
        });
        connections.clear();
        log.info("已断开所有设备连接");
    }

    public Object readVariable(Device device, String variableName) {
        ProtocolHandler handler = getConnection(device);
        Object variableObj = device.findVariableByName(variableName);

        if (variableObj == null) {
            throw new RuntimeException("Variable not found: " + variableName);
        }

        String address;
        String dataType;
        double scale = 1.0;
        int offset = 0;

        if (variableObj instanceof DeviceModbusTcp.Variable variable) {
            address = variable.getAddress();
            dataType = variable.getDataType();
            scale = variable.getScale();
            offset = variable.getOffset() != null ? variable.getOffset() : 0;
        } else if (variableObj instanceof Map) {
            Map<String, Object> variableMap = (Map<String, Object>) variableObj;
            address = (String) variableMap.get("address");
            dataType = (String) variableMap.get("type");
            Number scaleNum = (Number) variableMap.get("scale");
            if (scaleNum != null) scale = scaleNum.doubleValue();
            Number offsetNum = (Number) variableMap.get("offset");
            if (offsetNum != null) offset = offsetNum.intValue();
        } else {
            throw new RuntimeException("Invalid variable format for: " + variableName);
        }

        // 计算实际寄存器地址：address + offset
        int actualAddress = parseAddressToRegisterOffset(address) + offset;
        Object value = handler.read(String.valueOf(actualAddress), dataType);

        // 只对读取的值应用 scale，不对 offset 做处理（offset 已体现在地址中）
        if (value instanceof Number && scale != 1.0) {
            value = ((Number) value).doubleValue() * scale;
        }

        return value;
    }

    public Map<String, Object> readVariables(Device device, List<String> variableNames) {
        if (variableNames == null || variableNames.isEmpty()) {
            return new HashMap<>();
        }

        if (!(device instanceof DeviceModbusTcp)) {
            log.warn("协议 {} 不支持批量读取", device.getProtocol());
            return new HashMap<>();
        }

        DeviceModbusTcp modbusDevice = (DeviceModbusTcp) device;
        List<DeviceModbusTcp.Variable> variables = variableNames.stream()
                .map(modbusDevice::findVariableByName)
                .filter(Objects::nonNull)
                .map(obj -> (DeviceModbusTcp.Variable) obj)
                .collect(java.util.stream.Collectors.toList());

        if (variables.isEmpty()) {
            return new HashMap<>();
        }

        // 计算每个变量的实际地址（address + offset）
        int minAddr = parseAddressToRegisterOffset(variables.get(0).getAddress()) 
                      + (variables.get(0).getOffset() != null ? variables.get(0).getOffset() : 0);
        int maxAddr = minAddr;
        for (DeviceModbusTcp.Variable v : variables) {
            int baseAddr = parseAddressToRegisterOffset(v.getAddress());
            int offset = v.getOffset() != null ? v.getOffset() : 0;
            int addr = baseAddr + offset;
            int count = v.getRegisterCount();
            int end = addr + Math.max(count - 1, 0);
            if (addr < minAddr) minAddr = addr;
            if (end > maxAddr) maxAddr = end;
        }

        int totalCount = maxAddr - minAddr + 1;

        ProtocolHandler handler = getConnection(device);
        Object rawResult = handler.readRegisters(String.valueOf(minAddr + 40001), totalCount);

        short[] registers;
        if (rawResult instanceof short[] arr) {
            registers = arr;
        } else if (rawResult instanceof Number num) {
            registers = new short[] { num.shortValue() };
        } else {
            log.error("意外的原始结果类型: {}", rawResult.getClass().getName());
            return new HashMap<>();
        }

        Map<String, Object> results = new HashMap<>();
        for (DeviceModbusTcp.Variable variable : variables) {
            String name = variable.getName();
            int baseAddr = parseAddressToRegisterOffset(variable.getAddress());
            int offset = variable.getOffset() != null ? variable.getOffset() : 0;
            int startAddr = baseAddr + offset;
            int count = variable.getRegisterCount();
            double scale = variable.getScale() != null ? variable.getScale() : 1.0;

            if (count == 1) {
                int index = startAddr - minAddr;
                if (index >= 0 && index < registers.length) {
                    Object value = registers[index];
                    // 应用 scale
                    if (scale != 1.0) {
                        value = ((Number) value).doubleValue() * scale;
                    }
                    results.put(name, value);
                } else {
                    results.put(name, "READ_ERROR: address out of range");
                }
            } else if (count > 1) {
                int regOffset = startAddr - minAddr;
                if (regOffset >= 0 && regOffset + count <= registers.length) {
                    short[] slice = new short[count];
                    System.arraycopy(registers, regOffset, slice, 0, count);
                    results.put(name, slice);
                } else {
                    results.put(name, "READ_ERROR: address out of range");
                }
            }
        }

        return results;
    }

    private int parseAddressToRegisterOffset(String address) {
        if (address == null) return 0;
        String numeric = address.replaceAll("[^0-9]", "");
        if (numeric.isEmpty()) return 0;
        int addr = Integer.parseInt(numeric);
        if (addr >= 40001 && addr <= 49999) return addr - 40001;
        if (addr >= 30001 && addr <= 39999) return addr - 30001;
        if (addr >= 10001 && addr <= 19999) return addr - 10001;
        return addr;
    }

    public boolean writeVariable(Device device, String variableName, Object value) {
        ProtocolHandler handler = getConnection(device);
        Object variableObj = device.findVariableByName(variableName);

        if (variableObj == null) {
            throw new RuntimeException("Variable not found: " + variableName);
        }

        String address;
        String dataType;
        double scale = 1.0;
        int offset = 0;

        if (variableObj instanceof DeviceModbusTcp.Variable variable) {
            address = variable.getAddress();
            dataType = variable.getDataType();
            scale = variable.getScale();
            offset = variable.getOffset() != null ? variable.getOffset() : 0;
        } else if (variableObj instanceof Map) {
            Map<String, Object> variableMap = (Map<String, Object>) variableObj;
            address = (String) variableMap.get("address");
            dataType = (String) variableMap.get("type");
            Number scaleNum = (Number) variableMap.get("scale");
            if (scaleNum != null) scale = scaleNum.doubleValue();
            Number offsetNum = (Number) variableMap.get("offset");
            if (offsetNum != null) offset = offsetNum.intValue();
        } else {
            throw new RuntimeException("Invalid variable format for: " + variableName);
        }

        // 计算实际寄存器地址：address + offset
        int actualAddress = parseAddressToRegisterOffset(address) + offset;

        Object writeValue = value;
        // 只对写入的值应用 scale
        if (writeValue instanceof Number && scale != 0.0) {
            writeValue = ((Number) writeValue).doubleValue() / scale;
        }

        return handler.write(String.valueOf(actualAddress), writeValue, dataType);
    }

    public void scheduleReconnect(String deviceId, long intervalMs, String projectId) {
        if (!connections.containsKey(deviceId)) {
            log.warn("设备未连接，无法定时重连: {}", deviceId);
            return;
        }

        scheduler.scheduleAtFixedRate(() -> {
            try {
                ProtocolHandler handler = connections.get(deviceId);
                if (handler == null || !handler.isConnected()) {
                    log.info("正在重连设备: {}", deviceId);
                    Device device = deviceRepository.findById(deviceId, projectId).orElse(null);
                    if (device != null) {
                        getConnection(device);
                    }
                }
            } catch (Exception e) {
                log.error("定时重连失败: {}", deviceId, e);
            }
        }, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
    }

    public boolean isDeviceOnline(String deviceId) {
        ProtocolHandler handler = connections.get(deviceId);
        return handler != null && handler.isConnected();
    }

    public Map<String, Boolean> getAllDeviceStatus() {
        Map<String, Boolean> status = new ConcurrentHashMap<>();
        connections.forEach((deviceId, handler) -> {
            status.put(deviceId, handler.isConnected());
        });
        return status;
    }

    private ProtocolHandler createHandler(Device device) {
        String protocol = device.getProtocol().toLowerCase();
        Object config = device.getConnectionParams();

        switch (protocol) {
            case "modbus_tcp" -> {
                if (config instanceof DeviceModbusTcp.ModbusTcpConnection modbusConfig) {
                    return new ModbusTcpHandler(modbusConfig);
                } else {
                    throw new RuntimeException("Invalid connection config type for modbus_tcp: " + config.getClass());
                }
            }
            case "mqtt" -> {
                if (config instanceof DeviceMqtt.MqttConnection mqttConfig) {
                    return new MqttHandler(mqttConfig);
                } else {
                    throw new RuntimeException("Invalid connection config type for mqtt: " + config.getClass());
                }
            }
            case "http", "https" -> {
                if (config instanceof DeviceHttp.HttpConnection httpConfig) {
                    return new HttpHandler(httpConfig);
                } else {
                    throw new RuntimeException("Invalid connection config type for http: " + config.getClass());
                }
            }
            case "tcp" -> {
                if (config instanceof DeviceTcp.TcpConnection tcpConfig) {
                    return new TcpHandler(tcpConfig);
                } else {
                    throw new RuntimeException("Invalid connection config type for tcp: " + config.getClass());
                }
            }
            case "ttl" -> {
                if (config instanceof DeviceTtl.TtlConnection ttlConfig) {
                    return new TtlHandler(ttlConfig);
                } else {
                    throw new RuntimeException("Invalid connection config type for ttl: " + config.getClass());
                }
            }
            case "modbus_rtu" -> {
                if (config instanceof DeviceModbusRtu.ModbusRtuConnection modbusRtuConfig) {
                    return new ModbusRtuHandler(modbusRtuConfig);
                } else {
                    throw new RuntimeException("Invalid connection config type for modbus_rtu: " + config.getClass());
                }
            }
            default -> throw new RuntimeException("Unsupported protocol: " + protocol);
        }
    }
}
