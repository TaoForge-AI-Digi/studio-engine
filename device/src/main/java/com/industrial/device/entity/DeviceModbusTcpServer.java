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
 * Modbus TCP 服务器设备
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DeviceModbusTcpServer extends Device {

    private ModbusTcpServerConnection connection;
    private List<ServerVariable> variables;

    public DeviceModbusTcpServer(String id, String name, ModbusTcpServerConnection connection, List<ServerVariable> variables) {
        this.id = id;
        this.name = name;
        this.protocol = "modbus_tcp_server";
        this.connection = connection;
        this.variables = variables;
    }

    @Override
    @JSONField(serialize = false)
    public ModbusTcpServerConnection getConnectionParams() {
        return this.connection;
    }

    @Override
    public List<ServerVariable> getVariables() {
        return this.variables;
    }

    @Override
    public ServerVariable findVariableByName(String name) {
        if (this.variables != null) {
            return this.variables.stream()
                    .filter(var -> Objects.equals(name, var.getName()))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModbusTcpServerConnection {
        private String ip = "0.0.0.0";
        @JsonProperty("port")
        private Integer port = 502;
        @JsonProperty("max_connections")
        private Integer maxConnections = 10;
        @JsonProperty("unit_id")
        private Integer unitId = 1;
        private String byteOrder = "BIG_ENDIAN";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ServerVariable {
        private Integer id;
        private String name;
        private String address;
        private String dataType = "INT16";
        private Integer registerCount = 1;
        private Double scale = 1.0;
        private String description;
        private Integer offset;
        private Object currentValue;
        private Boolean writable = true;
    }
}
