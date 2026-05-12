package com.industrial.device.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * HTTP协议设备
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DeviceHttp extends Device {

    private HttpConnection connection;
    private List<Map<String, Object>> variables;

    public DeviceHttp(String id, String name, HttpConnection connection) {
        this.id = id;
        this.name = name;
        this.protocol = "http";
        this.connection = connection;
    }

    @Override
    @JSONField(serialize = false)
    public HttpConnection getConnectionParams() {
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
    public static class HttpConnection {
        private String url;
        private String method;
        private Integer timeoutMs;
        private String encoding;
        @JsonInclude(JsonInclude.Include.NON_NULL)
        private java.util.Map<String, String> headers;

        /**
         * 使用配置默认值初始化连接参数
         */
        public void applyDefaults(com.industrial.common.config.AppConfig config) {
            com.industrial.common.config.AppConfig.HttpConfig httpConfig = config.getHttp();
            if (this.url == null) {
                this.url = httpConfig.getDefaultUrl();
            }
            if (this.timeoutMs == null) {
                this.timeoutMs = httpConfig.getDefaultTimeout();
            }
            if (this.encoding == null) {
                this.encoding = "UTF-8";
            }
            if (this.method == null) {
                this.method = "GET";
            }
        }
    }
}
