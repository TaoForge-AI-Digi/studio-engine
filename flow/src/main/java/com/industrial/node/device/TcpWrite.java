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
import com.industrial.util.TypeConvertUtil;
import com.industrial.util.VariableResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_TCP_WRITE)
@NodeName("TCP写入")
@NodeCategory(tag = "device_nodes", name = "设备操作", icon = "")
@RequiredArgsConstructor
public class TcpWrite implements FlowNodeExecutor {

    private final DeviceIndexService deviceIndexService;
    private final DeviceConnectionManager connectionManager;

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        var config = context.resolveConfig(context.findNodeBySeq(context.getCurrentNodeSeq()).getConfig());

        String deviceId = TypeConvertUtil.toString(config.get("deviceId"));
        if (deviceId == null || deviceId.isEmpty()) {
            throw BizException.validateFailed("设备ID不能为空");
        }

        String contentType = TypeConvertUtil.toString(config.getOrDefault("contentType", "string"), "string");
        Boolean appendTerminator = TypeConvertUtil.toBoolean(config.get("appendTerminator"), false);
        String terminator = TypeConvertUtil.toString(config.getOrDefault("terminator", "\n"), "\n");

        VariableResolver.ReferenceResolver resolver = new VariableResolver.FlowContextResolver(context);
        Object contentValue = VariableResolver.resolve(config.get("contentSource"), resolver);

        if (contentValue == null) {
            throw BizException.validateFailed("写入内容不能为空");
        }

        String valueStr = String.valueOf(contentValue);
        if (Boolean.TRUE.equals(appendTerminator)) {
            valueStr = valueStr + terminator;
        }

        Device device = deviceIndexService.findDeviceById(deviceId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        log.info("TCP写入节点执行: deviceId={}, contentType={}, value={}", deviceId, contentType, valueStr);

        ProtocolHandler handler = connectionManager.getConnection(device);
        String dataType = "hex".equalsIgnoreCase(contentType) ? "HEX" : "STRING";
        boolean success = handler.write("0", valueStr, dataType);

        if (!success) {
            throw new RuntimeException("TCP写入失败: deviceId=" + deviceId);
        }

        log.info("TCP写入完成: deviceId={}", deviceId);
    }
}
