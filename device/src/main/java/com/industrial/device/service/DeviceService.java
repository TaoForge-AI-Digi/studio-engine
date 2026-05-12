package com.industrial.device.service;

import com.industrial.common.BizException;
import com.industrial.common.PageRequest;
import com.industrial.common.PageResult;
import com.industrial.device.dto.ConnectionTestResultDTO;
import com.industrial.device.entity.*;
import com.industrial.device.protocol.DeviceConnectionManager;
import com.industrial.device.protocol.ProtocolHandler;
import com.industrial.device.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 设备服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final DeviceIndexService deviceIndexService;
    private final DeviceConnectionManager connectionManager;

    @Transactional(readOnly = true)
    public List<Device> getAllDevices(String projectId) {
        return deviceRepository.findAll(projectId);
    }

    @Transactional(readOnly = true)
    public PageResult<Device> getDevicePage(String projectId, PageRequest request) {
        List<Device> allDevices = deviceRepository.findAll(projectId);
        return paginate(allDevices, request, d -> d);
    }

    @Transactional(readOnly = true)
    public Device getDeviceById(String id, String projectId) {
        return deviceRepository.findById(id, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(id));
    }

    @Transactional(readOnly = true)
    public List<Device> getDevicesByProtocol(String protocol, String projectId) {
        return deviceRepository.findByProtocol(protocol, projectId);
    }

    @Transactional(readOnly = true)
    public List<Device> getEnabledDevices(String projectId) {
        return deviceRepository.findByEnabled(true, projectId);
    }

    @Transactional(readOnly = true)
    public List<Device> getOnlineDevices(String projectId) {
        Map<String, Boolean> connectionStatus = connectionManager.getAllDeviceStatus();

        return deviceRepository.findAll(projectId).stream()
                .peek(device -> device.setOnline(connectionStatus.getOrDefault(device.getId(), false)))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResult<Device> searchDevices(String projectId, String keyword, PageRequest request) {
        List<Device> results = deviceRepository.searchByName(keyword, projectId);
        return paginate(results, request, d -> d);
    }

    @Transactional
    public Device createDevice(String projectId, Device device) {
        String protocol = device.getProtocol().toLowerCase();
        if (!Arrays.asList("modbus_tcp_server", "modbus_tcp", "ttl", "mqtt", "tcp", "http", "https", "modbus_rtu").contains(protocol)) {
            throw new BizException(500, "不存在当前协议: " + protocol);
        }

        if (device instanceof DeviceModbusTcp modbusDevice) {
            if (modbusDevice.getVariables() == null || modbusDevice.getVariables().isEmpty()) {
                throw new BizException(500, "modbus_tcp协议变量不能为空");
            }
        } else if (device instanceof DeviceModbusRtu modbusDevice) {
            if (modbusDevice.getVariables() == null || modbusDevice.getVariables().isEmpty()) {
                throw new BizException(500, "modbus_rtu协议变量不能为空");
            }
        }

        device.setId(UUID.randomUUID().toString().replace("-", ""));
        device.setOnline(false);
        Device saved = deviceRepository.save(device, projectId);
        deviceIndexService.updateDeviceCache(projectId, saved);
        log.info("创建设备: id={}, name={}, protocol={}", saved.getId(), saved.getName(), saved.getProtocol());
        return saved;
    }

    @Transactional
    public Device updateDevice(String id, String projectId, Device device) {
        Device existing = deviceRepository.findById(id, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(id));

        connectionManager.disconnectDevice(id);

        existing.setName(device.getName());
        existing.setProtocol(device.getProtocol());
        existing = device;
        existing.setId(id);
        existing.setOnline(false);

        Device saved = deviceRepository.save(existing, projectId);
        deviceIndexService.updateDeviceCache(projectId, saved);
        log.info("更新设备: id={}, name={}, protocol={}", saved.getId(), saved.getName(), saved.getProtocol());
        return saved;
    }

    @Transactional
    public void deleteDevice(String id, String projectId) {
        if (!deviceRepository.existsById(id, projectId)) {
            throw BizException.deviceNotFound(id);
        }
        connectionManager.disconnectDevice(id);
        deviceRepository.deleteById(id, projectId);
        deviceIndexService.removeDeviceFromCache(projectId, id);
        log.info("删除设备: id={}", id);
    }

    @Transactional
    public Device enableDevice(String id, String projectId) {
        Device device = deviceRepository.findById(id, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(id));
        device.setEnabled(true);
        Device saved = deviceRepository.save(device, projectId);
        log.info("启用设备: id={}", id);
        return saved;
    }

    @Transactional
    public Device disableDevice(String id, String projectId) {
        Device device = deviceRepository.findById(id, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(id));
        device.setEnabled(false);
        connectionManager.disconnectDevice(id);
        Device saved = deviceRepository.save(device, projectId);
        log.info("禁用设备: id={}", id);
        return saved;
    }

    public ConnectionTestResultDTO testConnection(Device device) {
        long startTime = System.currentTimeMillis();
        try {
            ProtocolHandler handler;

            String protocol = device.getProtocol().toLowerCase();
            switch (protocol) {
                case "modbus_tcp_server" -> {
                    handler = new com.industrial.device.protocol.ModbusTcpServerHandler((DeviceModbusTcpServer) device);
                }
                case "modbus_tcp" -> {
                    DeviceModbusTcp.ModbusTcpConnection conn = (DeviceModbusTcp.ModbusTcpConnection) device.getConnectionParams();
                    handler = new com.industrial.device.protocol.ModbusTcpHandler(conn);
                }
                case "mqtt" -> handler = new com.industrial.device.protocol.MqttHandler((DeviceMqtt.MqttConnection) device.getConnectionParams());
                case "http", "https" -> handler = new com.industrial.device.protocol.HttpHandler((DeviceHttp.HttpConnection) device.getConnectionParams());
                case "tcp" -> handler = new com.industrial.device.protocol.TcpHandler((DeviceTcp.TcpConnection) device.getConnectionParams());
                case "ttl" -> {
                    DeviceTtl.TtlConnection conn = (DeviceTtl.TtlConnection) device.getConnectionParams();
                    handler = new com.industrial.device.protocol.TtlHandler(conn);
                }
                case "modbus_rtu" -> {
                    DeviceModbusRtu.ModbusRtuConnection conn = (DeviceModbusRtu.ModbusRtuConnection) device.getConnectionParams();
                    handler = new com.industrial.device.protocol.ModbusRtuHandler(conn);
                }
                default -> {
                    return ConnectionTestResultDTO.builder()
                            .success(false)
                            .message("Unsupported protocol: " + protocol)
                            .responseTime(System.currentTimeMillis() - startTime)
                            .build();
                }
            }

            ProtocolHandler.ConnectionTestResult result = handler.testConnection();

            return ConnectionTestResultDTO.builder()
                    .success(result.success())
                    .message(result.message())
                    .responseTime(result.responseTime())
                    .build();
        } catch (Exception e) {
            log.error("连接测试失败", e);
            return ConnectionTestResultDTO.builder()
                    .success(false)
                    .message("Connection failed: " + e.getMessage())
                    .errorDetail(e.getMessage())
                    .responseTime(System.currentTimeMillis() - startTime)
                    .build();
        }
    }

    @Transactional
    public Device addVariable(String projectId, String deviceId, Map<String, Object> variable) {
        Device device = deviceRepository.findById(deviceId, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        if (device instanceof DeviceModbusTcp modbusDevice) {
            if (modbusDevice.getVariables() == null) {
                modbusDevice.setVariables(new ArrayList<>());
            }
            String varId = UUID.randomUUID().toString().replace("-", "");
            variable.put("id", varId);
            DeviceModbusTcp.Variable newTag = new DeviceModbusTcp.Variable();
            newTag.setName((String) variable.get("name"));
            newTag.setAddress((String) variable.get("address"));
            newTag.setDataType((String) variable.get("type"));
            newTag.setRegisterCount(((Number) variable.getOrDefault("register_count", 1)).intValue());
            newTag.setScale(((Number) variable.getOrDefault("scale", 1.0)).doubleValue());
            newTag.setDescription((String) variable.get("description"));
            modbusDevice.getVariables().add(newTag);
        } else if (device instanceof DeviceModbusTcpServer modbusDevice) {
            if (modbusDevice.getVariables() == null) {
                modbusDevice.setVariables(new ArrayList<>());
            }
            String varId = UUID.randomUUID().toString().replace("-", "");
            variable.put("id", varId);
            DeviceModbusTcpServer.ServerVariable newTag = new DeviceModbusTcpServer.ServerVariable();
            newTag.setName((String) variable.get("name"));
            newTag.setAddress((String) variable.get("address"));
            newTag.setDataType((String) variable.get("type"));
            newTag.setRegisterCount(((Number) variable.getOrDefault("register_count", 1)).intValue());
            newTag.setScale(((Number) variable.getOrDefault("scale", 1.0)).doubleValue());
            newTag.setDescription((String) variable.get("description"));
            modbusDevice.getVariables().add(newTag);
        } else if (device instanceof DeviceTtl DeviceTtl) {
            if (DeviceTtl.getVariables() == null) {
                DeviceTtl.setVariables(new java.util.ArrayList<>());
            }
            String varId = UUID.randomUUID().toString().replace("-", "");
            variable.put("id", varId);
            DeviceTtl.getVariables().add(variable);
        } else {
            throw new BizException(500, "Cannot add variable to device of type: " + device.getClass().getSimpleName());
        }

        Device saved = deviceRepository.save(device, projectId);
        log.info("设备添加变量/标签: deviceId={}, varName={}", deviceId, variable.get("name"));
        return saved;
    }

    @Transactional
    public Device updateVariable(String projectId, String deviceId, String varId, Map<String, Object> variable) {
        Device device = deviceRepository.findById(deviceId, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        boolean updated = false;
        if (device instanceof DeviceModbusTcp modbusDevice) {
            if (modbusDevice.getVariables() != null) {
                for (int i = 0; i < modbusDevice.getVariables().size(); i++) {
                    DeviceModbusTcp.Variable tag = modbusDevice.getVariables().get(i);
                    if (Objects.equals(varId, tag.getId())) {
                        if (variable.containsKey("name")) tag.setName((String) variable.get("name"));
                        if (variable.containsKey("address")) tag.setAddress((String) variable.get("address"));
                        if (variable.containsKey("dataType")) tag.setDataType((String) variable.get("dataType"));
                        if (variable.containsKey("register_count")) tag.setRegisterCount(((Number) variable.get("register_count")).intValue());
                        if (variable.containsKey("scale")) tag.setScale(((Number) variable.get("scale")).doubleValue());
                        if (variable.containsKey("description")) tag.setDescription((String) variable.get("description"));
                        updated = true;
                        break;
                    }
                }
            }
        } else if (device instanceof DeviceModbusTcpServer modbusDevice) {
            if (modbusDevice.getVariables() != null) {
                for (int i = 0; i < modbusDevice.getVariables().size(); i++) {
                    DeviceModbusTcpServer.ServerVariable tag = modbusDevice.getVariables().get(i);
                    if (Objects.equals(varId, tag.getId())) {
                        if (variable.containsKey("name")) tag.setName((String) variable.get("name"));
                        if (variable.containsKey("address")) tag.setAddress((String) variable.get("address"));
                        if (variable.containsKey("dataType")) tag.setDataType((String) variable.get("dataType"));
                        if (variable.containsKey("register_count")) tag.setRegisterCount(((Number) variable.get("register_count")).intValue());
                        if (variable.containsKey("scale")) tag.setScale(((Number) variable.get("scale")).doubleValue());
                        if (variable.containsKey("description")) tag.setDescription((String) variable.get("description"));
                        updated = true;
                        break;
                    }
                }
            }
        } else if (device instanceof DeviceTtl DeviceTtl) {
            if (DeviceTtl.getVariables() != null) {
                for (Object varObj : DeviceTtl.getVariables()) {
                    if (varObj instanceof Map) {
                        Map<String, Object> varMap = (Map<String, Object>) varObj;
                        if (Objects.equals(varId, varMap.get("id"))) {
                            varMap.putAll(variable);
                            varMap.put("id", varId);
                            updated = true;
                            break;
                        }
                    }
                }
            }
        }

        if (!updated) {
            throw BizException.validateFailed("Variable/Tag not found: " + varId);
        }

        Device saved = deviceRepository.save(device, projectId);
        log.info("更新设备变量/标签: deviceId={}, varId={}", deviceId, varId);
        return saved;
    }

    @Transactional
    public Device removeVariable(String projectId, String deviceId, String varId) {
        Device device = deviceRepository.findById(deviceId, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        boolean removed = false;
        if (device instanceof DeviceModbusTcp modbusDevice) {
            if (modbusDevice.getVariables() != null) {
                removed = modbusDevice.getVariables().removeIf(tag -> Objects.equals(varId, tag.getId()));
            }
        } else if (device instanceof DeviceTtl DeviceTtl) {
            if (DeviceTtl.getVariables() != null) {
                removed = DeviceTtl.getVariables().removeIf(varMap -> Objects.equals(varId, varMap.get("id")));
            }
        }

        if (!removed) {
            throw BizException.validateFailed("Variable/Tag not found: " + varId);
        }

        Device saved = deviceRepository.save(device, projectId);
        log.info("删除设备变量/标签: deviceId={}, varId={}", deviceId, varId);
        return saved;
    }

    public Object readVariable(String deviceId, String projectId, String variableName) {
        Device device = deviceRepository.findById(deviceId, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        Object variable = device.findVariableByName(variableName);
        if (variable == null) {
            throw BizException.validateFailed("Variable/Tag not found: " + variableName);
        }

        return connectionManager.readVariable(device, variableName);
    }

    public Map<String, Object> readVariables(String deviceId, String projectId, List<String> variableNames) {
        Device device = deviceRepository.findById(deviceId, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        return connectionManager.readVariables(device, variableNames);
    }

    public void writeVariable(String deviceId, String projectId, String variableName, Object value) {
        Device device = deviceRepository.findById(deviceId, projectId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        Object variable = device.findVariableByName(variableName);
        if (variable == null) {
            throw BizException.validateFailed("Variable/Tag not found: " + variableName);
        }

        if (variable instanceof Map) {
            Map<String, Object> varMap = (Map<String, Object>) variable;
            String accessType = (String) varMap.get("access_type");
            if (accessType != null && !"write".equals(accessType) && !"readWrite".equals(accessType)) {
                throw BizException.validateFailed("Variable/Tag not writable: " + variableName);
            }
        }

        connectionManager.writeVariable(device, variableName, value);
    }

    private <S, T> PageResult<T> paginate(List<S> source, PageRequest request, java.util.function.Function<S, T> converter) {
        int pageNum = request.getValidPageNum();
        int pageSize = request.getValidPageSize();
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, source.size());

        List<T> pagedList;
        if (fromIndex >= source.size()) {
            pagedList = Collections.emptyList();
        } else {
            pagedList = source.subList(fromIndex, toIndex).stream()
                    .map(converter)
                    .collect(Collectors.toList());
        }

        return PageResult.of(pagedList, source.size(), pageNum, pageSize);
    }
}
