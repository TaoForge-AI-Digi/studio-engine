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
@NodeType(FlowConstants.NODE_TYPE_TTL_WRITE)
@NodeName("TTL写入")
@NodeCategory(tag = "device_nodes", name = "设备操作", icon = "")
@RequiredArgsConstructor
public class TTLWrite implements FlowNodeExecutor {

    private final DeviceIndexService deviceIndexService;
    private final DeviceConnectionManager connectionManager;

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        var config = context.resolveConfig(context.findNodeBySeq(context.getCurrentNodeSeq()).getConfig());

        String deviceId = TypeConvertUtil.toString(config.get("deviceId"));
        if (deviceId == null || deviceId.isEmpty()) {
            throw BizException.validateFailed("设备ID不能为空");
        }

        Boolean addLineBreak = TypeConvertUtil.toBoolean(config.get("addLineBreak"), false);
        String lineBreakType = TypeConvertUtil.toString(config.getOrDefault("lineBreakType", "\n"), "\n");

        VariableResolver.ReferenceResolver resolver = new VariableResolver.FlowContextResolver(context);
        Object writeValue = VariableResolver.resolve(config.get("writeValue"), resolver);

        if (writeValue == null) {
            throw BizException.validateFailed("写入值不能为空");
        }

        String valueStr = String.valueOf(writeValue);
        if (Boolean.TRUE.equals(addLineBreak)) {
            valueStr = valueStr + lineBreakType;
        }

        Device device = deviceIndexService.findDeviceById(deviceId)
                .orElseThrow(() -> BizException.deviceNotFound(deviceId));

        log.info("TTL写入节点执行: deviceId={}, value={}", deviceId, valueStr);

        ProtocolHandler handler = connectionManager.getConnection(device);
        boolean success = handler.write("0", valueStr, "STRING");

        if (!success) {
            throw new RuntimeException("TTL写入失败: deviceId=" + deviceId);
        }

        log.info("TTL写入完成: deviceId={}", deviceId);
    }
}
