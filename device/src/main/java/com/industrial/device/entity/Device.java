package com.industrial.device.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.alibaba.fastjson.annotation.JSONType;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

/**
 * 设备基础实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JSONType(
        typeKey = "protocol",
        seeAlso = {DeviceModbusTcpServer.class, DeviceModbusTcp.class, DeviceTtl.class, DeviceMqtt.class,
                DeviceTcp.class, DeviceModbusRtu.class, DeviceHttp.class}
)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "protocol", visible = true)
@JsonSubTypes({
        @JsonSubTypes.Type(value = DeviceModbusTcp.class, name = "modbus_tcp"),
        @JsonSubTypes.Type(value = DeviceModbusTcpServer.class, name = "modbus_tcp_server"),
        @JsonSubTypes.Type(value = DeviceTtl.class, name = "ttl"),
        @JsonSubTypes.Type(value = DeviceMqtt.class, name = "mqtt"),
        @JsonSubTypes.Type(value = DeviceTcp.class, name = "tcp"),
        @JsonSubTypes.Type(value = DeviceModbusRtu.class, name = "modbus_rtu"),
        @JsonSubTypes.Type(value = DeviceHttp.class, name = "http")
})
public abstract class Device {
    
    protected String id;
    protected String name;
    public String protocol;
    protected String description;
    protected Boolean enabled = true;
    protected Boolean online = false;
    protected String groupName;
    protected LocalDateTime lastHeartbeat;
    
    @JSONField(name = "createTime", format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JSONField(name = "updateTime", format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createTime = now;
        this.updateTime = now;
    }

    public void onUpdate() {
        this.updateTime = LocalDateTime.now();
    }

    public abstract Object getConnectionParams();
    public abstract Object getVariables();
    public abstract Object findVariableByName(String name);
}
