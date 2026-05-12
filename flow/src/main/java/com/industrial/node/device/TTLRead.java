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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_TTL_READ)
@NodeName("TTL读取")
@MaxOutputVariables(1)
@NodeCategory(tag = "device_nodes", name = "设备操作", icon = "")
@RequiredArgsConstructor
public class TTLRead implements FlowNodeExecutor {

    private final DeviceIndexService deviceIndexService;
    private final DeviceConnectionManager connectionManager;

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        var config = context.resolveConfig(context.findNodeBySeq(context.getCurrentNodeSeq()).getConfig());

        String deviceId = TypeConvertUtil.toString(config.get("deviceId"));

        if (deviceId == null || deviceId.isEmpty()) {
            throw BizException.validateFailed("设备ID不能为空");
        }

        Device device = deviceIndexService.findDeviceById(deviceId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        log.info("TTL读取节点执行: deviceId={}", deviceId);

        ProtocolHandler handler = connectionManager.getConnection(device);
        Object readResult = handler.read("0", "STRING");

        String outputVarName = getOutputVariableName(context);
        Object result = readResult != null ? readResult.toString().trim() : null;
        context.putNodeOutputs(context.getCurrentNodeSeq(), Map.of(outputVarName, result));

        log.info("TTL读取完成: deviceId={}, result={}", deviceId, result);
    }

    private String getOutputVariableName(FlowExecutionContext context) {
        var node = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (node.getOutputs() != null && !node.getOutputs().isEmpty()) {
            return node.getOutputs().keySet().iterator().next();
        }
        return "result";
    }
}
