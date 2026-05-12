package com.industrial.util;

import com.industrial.common.BizException;
import com.industrial.device.entity.Device;
import com.industrial.device.protocol.DeviceConnectionManager;
import com.industrial.device.protocol.ProtocolHandler;
import com.industrial.device.service.DeviceIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 设备操作辅助工具类
 * 统一处理设备获取和连接管理的公共逻辑
 */
@Slf4j
@RequiredArgsConstructor
public class DeviceOperationHelper {

    private final DeviceIndexService deviceIndexService;
    private final DeviceConnectionManager connectionManager;

    /**
     * 根据设备ID获取设备实体
     *
     * @param deviceId 设备ID
     * @return 设备实体
     * @throws BizException 如果设备不存在
     */
    public Device getDevice(String deviceId) {
        return deviceIndexService.findDeviceById(deviceId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));
    }

    /**
     * 根据设备ID获取协议处理器
     *
     * @param deviceId 设备ID
     * @return 协议处理器
     */
    public ProtocolHandler getHandler(String deviceId) {
        Device device = getDevice(deviceId);
        return connectionManager.getConnection(device);
    }

    /**
     * 获取输出变量名称
     */
    public String getOutputVariableName(com.industrial.model.FlowNode node, String defaultName) {
        if (node.getOutputs() != null && !node.getOutputs().isEmpty()) {
            return node.getOutputs().keySet().iterator().next();
        }
        return defaultName;
    }
}
