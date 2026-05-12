package com.industrial.model;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 流程保存/更新请求模型
 * 支持创建新流程和更新已有流程
 */
@Data
public class CreateFlowRequest {

    /**
     * 流程ID，空字符串或null表示创建新流程
     */
    private String id;

    /**
     * 项目id
     */
    @NotBlank(message = "项目id不能为空")
    private String projectId;

    /**
     * 流程名称（必填）
     */
    @NotBlank(message = "流程名称不能为空")
    private String name;

    /**
     * 流程描述（可选）
     */
    private String desc;

    /**
     * 是否循环（更新时可选）
     */
    private Boolean loop;

    /**
     * 是否启用（更新时可选）
     */
    private Boolean enabled;

    /**
     * 流程节点列表
     */
    private List<FlowNode> nodes;
}
