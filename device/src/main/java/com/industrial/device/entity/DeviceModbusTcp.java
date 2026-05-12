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
 * Modbus TCP 设备
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DeviceModbusTcp extends Device {

    private ModbusTcpConnection connection;
    private List<Variable> variables;

    public DeviceModbusTcp(String id, String name, ModbusTcpConnection connection, List<Variable> variables) {
        this.id = id;
        this.name = name;
        this.protocol = "modbus_tcp";
        this.connection = connection;
        this.variables = variables;
    }

    @Override
    @JSONField(serialize = false)
    public ModbusTcpConnection getConnectionParams() {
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
    public static class ModbusTcpConnection {
        private String ip;
        @JsonProperty("port")
        private Integer port;
        @JsonProperty("timeout_ms")
        private Integer timeoutMs;
        @JsonProperty("unit_id")
        private Integer unitId;
        private String byteOrder;
        private Integer retryCount;
        private Integer retry;
        private Integer pollingInterval;

        /**
         * 使用配置默认值初始化连接参数
         */
        public void applyDefaults(com.industrial.common.config.AppConfig config) {
            com.industrial.common.config.AppConfig.ModbusConfig modbusConfig = config.getModbus();
            if (this.ip == null) {
                this.ip = modbusConfig.getDefaultHost();
            }
            if (this.port == null) {
                this.port = modbusConfig.getDefaultPort();
            }
            if (this.timeoutMs == null) {
                this.timeoutMs = modbusConfig.getDefaultTimeout();
            }
            if (this.unitId == null) {
                this.unitId = modbusConfig.getDefaultUnitId();
            }
            if (this.byteOrder == null) {
                this.byteOrder = com.industrial.common.ProtocolConstants.Modbus.BYTE_ORDER_BIG_ENDIAN;
            }
            if (this.retry == null) {
                this.retry = config.getDevice().getMaxRetryCount();
            }
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Variable {
        private Integer id;
        private String name;
        private String address;
        private Integer registerCount = 1;
        private Double scale = 1.0;
        private String description;
        private Integer offset;
        private String dataType = "INT16";
    }
}
