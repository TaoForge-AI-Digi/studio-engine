package com.industrial.node.device;

import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.common.BizException;
import com.industrial.constant.FlowConstants;
import com.industrial.context.FlowExecutionContext;
import com.industrial.device.entity.Device;
import com.industrial.device.protocol.DeviceConnectionManager;
import com.industrial.device.protocol.ProtocolHandler;
import com.industrial.device.service.DeviceIndexService;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.util.ModbusVariableHelper;
import com.industrial.util.TypeConvertUtil;
import com.industrial.util.VariableResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_MODBUS_WRITE)
@NodeName("Modbus TCP写入")
@NodeCategory(tag = "device_nodes", name = "设备操作", icon = "")
@RequiredArgsConstructor
public class ModbusTCPWrite implements FlowNodeExecutor {

    private final DeviceIndexService deviceIndexService;
    private final DeviceConnectionManager connectionManager;

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        var config = context.resolveConfig(context.findNodeBySeq(context.getCurrentNodeSeq()).getConfig());

        String deviceId = TypeConvertUtil.toString(config.get("deviceId"));
        String variableName = TypeConvertUtil.toString(config.get("variableName"));
        Object writeValueConfig = config.get("writeValue");

        if (deviceId == null || deviceId.isEmpty()) {
            throw BizException.validateFailed("设备ID不能为空");
        }
        if (variableName == null || variableName.isEmpty()) {
            throw BizException.validateFailed("变量名称不能为空");
        }
        if (writeValueConfig == null) {
            throw BizException.validateFailed("写入值不能为空");
        }

        VariableResolver.ReferenceResolver resolver = new VariableResolver.FlowContextResolver(context);
        Object writeValue = VariableResolver.resolve(writeValueConfig, resolver);

        if (writeValue == null || (writeValue instanceof String && ((String) writeValue).isEmpty())) {
            throw BizException.validateFailed("写入值不能为空");
        }

        Device device = deviceIndexService.findDeviceById(deviceId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        Object variable = device.findVariableByName(variableName);
        if (variable == null) {
            throw BizException.validateFailed("设备中未找到变量: " + variableName);
        }

        String address = ModbusVariableHelper.getAddress(variable);
        String dataType = ModbusVariableHelper.getDataType(variable);
        int registerCount = ModbusVariableHelper.getRegisterCount(variable);

        int registerAddress = ModbusVariableHelper.buildReadAddress(variable);

        log.info("Modbus TCP写入节点执行: deviceId={}, variable={}, address={}, registerAddress={}, registerCount={}, dataType={}, value={}",
                deviceId, variableName, address, registerAddress, registerCount, dataType, writeValue);

        writeToDevice(device, registerAddress, dataType, writeValue, registerCount, variableName);

        log.info("Modbus TCP写入完成: variable={}", variableName);
    }

    private void writeToDevice(Device device, int registerAddress, String dataType,
                              Object writeValue, int registerCount, String variableName) {
        ProtocolHandler handler = connectionManager.getConnection(device);

        boolean success;
        String upperDataType = dataType.toUpperCase();
        if ("STRING".equals(upperDataType) || "STR".equals(upperDataType)) {
            success = handler.write(String.valueOf(registerAddress), String.valueOf(writeValue), "STRING");
        } else {
            success = handler.write(String.valueOf(registerAddress), writeValue, dataType);
        }

        if (!success) {
            throw new RuntimeException("Modbus写入失败: variable=" + variableName + ", address=" + registerAddress);
        }
    }
}
