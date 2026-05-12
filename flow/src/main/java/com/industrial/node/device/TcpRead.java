package com.industrial.node.device;

import com.industrial.annotation.MaxOutputVariables;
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
import com.industrial.util.TypeConvertUtil;
import com.industrial.util.VariableResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_TCP_READ)
@NodeName("TCP读取")
@MaxOutputVariables(1)
@NodeCategory(tag = "device_nodes", name = "设备操作", icon = "")
@RequiredArgsConstructor
public class TcpRead implements FlowNodeExecutor {

    private final DeviceIndexService deviceIndexService;
    private final DeviceConnectionManager connectionManager;

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        var config = context.resolveConfig(context.findNodeBySeq(context.getCurrentNodeSeq()).getConfig());

        String deviceId = TypeConvertUtil.toString(config.get("deviceId"));
        if (deviceId == null || deviceId.isEmpty()) {
            throw BizException.validateFailed("设备ID不能为空");
        }

        String readMode = TypeConvertUtil.toString(config.getOrDefault("readMode", "delimiter"), "delimiter");
        String delimiter = TypeConvertUtil.toString(config.getOrDefault("delimiter", "\r\n"), "\r\n");
        Integer fixedLength = TypeConvertUtil.toInt(config.getOrDefault("fixedLength", 10), 10);
        Boolean trimWhitespace = TypeConvertUtil.toBoolean(config.getOrDefault("trimWhitespace", true), true);

        VariableResolver.ReferenceResolver resolver = new VariableResolver.FlowContextResolver(context);
        Object commandValue = VariableResolver.resolve(config.get("commandSource"), resolver);
        String command = commandValue != null ? String.valueOf(commandValue) : null;

        Device device = deviceIndexService.findDeviceById(deviceId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        log.info("TCP读取节点执行: deviceId={}, command={}, readMode={}, delimiter={}, fixedLength={}",
                deviceId, command, readMode, delimiter, fixedLength);

        ProtocolHandler handler = connectionManager.getConnection(device);

        if (command != null && !command.isEmpty()) {
            handler.write("0", command, "STRING");
            Thread.sleep(100);
        }

        Object readResult = "fixed".equals(readMode)
                ? handler.read("0", String.valueOf(fixedLength), "FIXED")
                : handler.read("0", delimiter, "DELIMITER");

        if (Boolean.TRUE.equals(trimWhitespace) && readResult != null) {
            readResult = readResult.toString().trim();
        }

        String outputVarName = getOutputVariableName(context);
        context.putNodeOutputs(context.getCurrentNodeSeq(), Map.of(outputVarName, readResult != null ? readResult.toString() : null));

        log.info("TCP读取完成: deviceId={}, result={}", deviceId, readResult);
    }

    private String getOutputVariableName(FlowExecutionContext context) {
        var node = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (node.getOutputs() != null && !node.getOutputs().isEmpty()) {
            return node.getOutputs().keySet().iterator().next();
        }
        return "result";
    }
}
