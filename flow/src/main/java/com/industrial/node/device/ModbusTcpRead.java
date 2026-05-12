package com.industrial.node.device;

import com.industrial.annotation.MaxOutputVariables;
import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.common.BizException;
import com.industrial.common.utils.DataTypeConverter;
import com.industrial.constant.FlowConstants;
import com.industrial.context.FlowExecutionContext;
import com.industrial.device.entity.Device;
import com.industrial.device.protocol.DeviceConnectionManager;
import com.industrial.device.protocol.ProtocolHandler;
import com.industrial.device.service.DeviceIndexService;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.util.ModbusVariableHelper;
import com.industrial.util.TypeConvertUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
@NodeType(FlowConstants.NODE_TYPE_MODBUS_READ)
@NodeName("Modbus读取")
@MaxOutputVariables(2)
@NodeCategory(tag = "device_nodes", name = "设备操作", icon = "")
public class ModbusTcpRead implements FlowNodeExecutor {

    private final DeviceIndexService deviceIndexService;
    private final DeviceConnectionManager connectionManager;

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        var config = context.resolveConfig(context.findNodeBySeq(context.getCurrentNodeSeq()).getConfig());

        String deviceId = TypeConvertUtil.toString(config.get("deviceId"));
        String variableName = TypeConvertUtil.toString(config.get("variableName"));
        Integer functionCode = TypeConvertUtil.toInt(config.get("functionCode"), 3);

        if (deviceId == null || deviceId.isEmpty()) {
            throw BizException.validateFailed("设备ID不能为空");
        }
        if (variableName == null || variableName.isEmpty()) {
            throw BizException.validateFailed("变量名称不能为空");
        }

        Device device = deviceIndexService.findDeviceById(deviceId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        Object variable = device.findVariableByName(variableName);
        if (variable == null) {
            throw BizException.validateFailed("设备中未找到变量: " + variableName);
        }

        int registerAddress = ModbusVariableHelper.buildReadAddress(variable);
        String dataType = ModbusVariableHelper.getDataType(variable);
        int registerCount = ModbusVariableHelper.getRegisterCount(variable);

        log.info("Modbus读取节点执行: deviceId={}, variable={}, functionCode={}, 寄存器地址={}, 寄存器个数={}",
                deviceId, variableName, functionCode, registerAddress, registerCount);

        Object result = readFromDevice(device, functionCode, registerAddress, dataType, registerCount);
        log.info("读取结果: {}", String.valueOf(result));

        double scale = ModbusVariableHelper.getScale(variable);
        int valueOffset = ModbusVariableHelper.getOffset(variable);
        if (scale != 1.0) {
            result = DataTypeConverter.applyScale(result, scale);
        }
        if (valueOffset != 0) {
            result = DataTypeConverter.applyOffset(result, valueOffset);
        }

        String outputVarName = getOutputVariableName(context);
        context.putNodeOutputs(context.getCurrentNodeSeq(), Map.of(outputVarName, result));

        log.info("Modbus读取完成: variable={}, result={}", variableName, result);
    }

    private Object readFromDevice(Device device, int functionCode, int registerAddress, String dataType, int registerCount) {
        ProtocolHandler handler = connectionManager.getConnection(device);
        String byteOrder = handler.getByteOrder();

        Object rawResult;
        if (registerCount > 1 || functionCode == 1 || functionCode == 2) {
            rawResult = handler.readRegisters(String.valueOf(registerAddress), registerCount);
        } else {
            rawResult = handler.read(String.valueOf(registerAddress), dataType);
        }

        return DataTypeConverter.convertByDataType(rawResult, dataType, byteOrder);
    }

    private String getOutputVariableName(FlowExecutionContext context) {
        var node = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (node.getOutputs() != null && !node.getOutputs().isEmpty()) {
            return node.getOutputs().keySet().iterator().next();
        }
        return "out1";
    }
}
