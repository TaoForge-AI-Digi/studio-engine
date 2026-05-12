package com.industrial.device.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * TTL设备
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DeviceTtl extends Device {

    private TtlConnection connection;
    private List<Map<String, Object>> variables;

    public DeviceTtl(String id, String name, TtlConnection connection) {
        this.id = id;
        this.name = name;
        this.protocol = "ttl";
        this.connection = connection;
    }

    @Override
    @JSONField(serialize = false)
    public TtlConnection getConnectionParams() {
        return this.connection;
    }

    @Override
    public List<Map<String, Object>> getVariables() {
        return this.variables;
    }

    @Override
    public Map<String, Object> findVariableByName(String name) {
        if (this.variables != null) {
            return this.variables.stream()
                    .filter(tag -> Objects.equals(name, tag.get("name")))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TtlConnection {
        private String portName;
        private Integer baudRate = 9600;
        private Integer dataBits = 8;
        private Integer stopBits = 1;
        private String parity = "none";
        private Integer timeoutMs = 1000;
    }
}
