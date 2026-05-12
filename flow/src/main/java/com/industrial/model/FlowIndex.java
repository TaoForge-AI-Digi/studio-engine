package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.Map;

/**
 * 流程索引模型
 * 用于flow_index.json文件
 */
@Data
public class FlowIndex {

    /**
     * 流程索引信息Map
     * key: flowId, value: FlowIndexInfo
     */
    @JSONField(name = "flows")
    private Map<String, FlowIndexInfo> flows;
}
