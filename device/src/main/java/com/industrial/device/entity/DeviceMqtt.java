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
 * MQTT设备
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DeviceMqtt extends Device {

    private MqttConnection connection;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<Map<String, Object>> variables;

    public DeviceMqtt(String id, String name, MqttConnection connection) {
        this.id = id;
        this.name = name;
        this.protocol = "mqtt";
        this.connection = connection;
    }

    @Override
    @JSONField(serialize = false)
    public MqttConnection getConnectionParams() {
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
                    .filter(var -> Objects.equals(name, var.get("name")))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MqttConnection {
        private String brokerUrl;
        private String clientId;
        private String username;
        private String password;
        private Integer qos = 1;
        private Integer timeoutMs = 30000;
        private Boolean cleanSession = true;
        private Integer keepAliveIntervalSec = 60;
        private String publishTopic;
        private String subscribeTopic;
    }
}
