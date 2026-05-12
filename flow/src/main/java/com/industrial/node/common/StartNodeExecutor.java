package com.industrial.node.common;

import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.constant.FlowConstants;
import com.industrial.context.FlowExecutionContext;
import com.industrial.node.FlowNodeExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_START)
@NodeName("开始节点")
@NodeCategory(tag = "common", name = "通用", icon = "")
public class StartNodeExecutor implements FlowNodeExecutor {

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        log.info("流程开始: executionId={}, flowId={}",
                context.getExecutionId(),
                context.getFlowId());
    }
}
