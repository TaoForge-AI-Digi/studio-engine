package com.industrial.device.entity;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * TCP设备
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DeviceTcp extends Device {

    private TcpConnection connection;
    private List<Map<String, Object>> variables;

    public DeviceTcp(String id, String name, TcpConnection connection) {
        this.id = id;
        this.name = name;
        this.protocol = "tcp";
        this.connection = connection;
    }

    @Override
    @JSONField(serialize = false)
    public TcpConnection getConnectionParams() {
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
                    .filter(variable -> Objects.equals(name, variable.get("name")))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TcpConnection {
        private String ip;
        private Integer port;
        private Integer timeoutMs;
        private String encoding;
        private String byteOrder;

        /**
         * 使用配置默认值初始化连接参数
         */
        public void applyDefaults(com.industrial.common.config.AppConfig config) {
            com.industrial.common.config.AppConfig.TcpConfig tcpConfig = config.getTcp();
            if (this.ip == null) {
                this.ip = tcpConfig.getDefaultHost();
            }
            if (this.port == null) {
                this.port = tcpConfig.getDefaultPort();
            }
            if (this.timeoutMs == null) {
                this.timeoutMs = tcpConfig.getDefaultTimeout();
            }
            if (this.encoding == null) {
                this.encoding = tcpConfig.getDefaultEncoding();
            }
            if (this.byteOrder == null) {
                this.byteOrder = com.industrial.common.ProtocolConstants.Modbus.BYTE_ORDER_BIG_ENDIAN;
            }
        }
    }
}
