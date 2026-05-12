package com.industrial.device.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Objects;

/**
 * Modbus RTU 设备
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DeviceModbusRtu extends Device {

    private ModbusRtuConnection connection;
    private List<Variable> variables;

    public DeviceModbusRtu(String id, String name, ModbusRtuConnection connection, List<Variable> variables) {
        this.id = id;
        this.name = name;
        this.protocol = "modbus_rtu";
        this.connection = connection;
        this.variables = variables;
    }

    @Override
    @JSONField(serialize = false)
    public ModbusRtuConnection getConnectionParams() {
        return this.connection;
    }

    @Override
    public List<Variable> getVariables() {
        return this.variables;
    }

    @Override
    public Variable findVariableByName(String name) {
        if (this.variables != null) {
            return this.variables.stream()
                    .filter(tag -> Objects.equals(name, tag.getName()))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModbusRtuConnection {
        private String portName = "COM1";
        private Integer baudRate = 9600;
        private Integer dataBits = 8;
        private Integer stopBits = 1;
        private String parity = "NONE";
        private Integer unitId = 1;
        private Integer timeoutMs = 5000;
        private String byteOrder = "BIG_ENDIAN";
        private Integer retryCount = 3;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Variable {
        private Integer id;
        private String name;
        private String address;
        private Integer functionCode = 3;
        private String type = "INT16";
        private Integer registerCount = 1;
        private Double scale = 1.0;
        private String description;
        private Integer offset = 0;
    }
}
