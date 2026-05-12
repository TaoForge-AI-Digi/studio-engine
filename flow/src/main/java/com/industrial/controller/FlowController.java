package com.industrial.controller;

import com.industrial.common.AjaxResult;
import com.industrial.common.exception.FlowException;
import com.industrial.context.FlowExecutionContext;
import com.industrial.model.CreateFlowRequest;
import com.industrial.model.FlowDefinition;
import com.industrial.model.FlowIndexInfo;
import com.industrial.model.NodeInfo;
import com.industrial.model.NodeOutputInfo;
import com.industrial.scheduler.FlowScheduler;
import com.industrial.service.FlowService;
import com.industrial.service.NodeDefinitionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/flow")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FlowController {

    private final FlowService flowService;
    private final FlowScheduler flowScheduler;
    private final NodeDefinitionService nodeDefinitionService;

    @PostMapping
    public AjaxResult<FlowIndexInfo> saveOrCreateFlow(@RequestBody @Valid CreateFlowRequest request) {
        try {
            String flowId = request.getId();
            FlowIndexInfo info;
            if (flowId == null || flowId.trim().isEmpty()) {
                info = flowService.createFlow(
                        request.getProjectId(),
                        request.getName(),
                        request.getDesc(),
                        request.getLoop(),
                        request.getEnabled(),
                        request.getNodes()
                );
            } else {
                info = flowService.saveFlow(
                        request.getProjectId(),
                        flowId,
                        request.getName(),
                        request.getDesc(),
                        request.getLoop(),
                        request.getEnabled(),
                        request.getNodes()
                );
            }
            return AjaxResult.success("流程保存成功", info);
        } catch (FlowException e) {
            return AjaxResult.error(e.getCode(), e.getMessage());
        }
    }

    /**
     * 导入流程接口
     * 接收前端上传的 JSON 文件和项目ID，将流程保存到项目目录下
     *
     * @param file      流程定义的 JSON 文件
     * @param projectId 项目ID
     * @return 导入的流程信息
     */
    @PostMapping("/import")
    public AjaxResult<FlowIndexInfo> importFlow(
            @RequestParam("file") MultipartFile file,
            @RequestParam("projectId") String projectId) {
        try {
            FlowIndexInfo info = flowService.importFlow(projectId, file);
            return AjaxResult.success("流程导入成功", info);
        } catch (FlowException e) {
            return AjaxResult.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("导入流程失败: {}", e.getMessage(), e);
            return AjaxResult.error("导入流程失败: " + e.getMessage());
        }
    }

    @GetMapping("/{projectId}")
    public AjaxResult<List<FlowIndexInfo>> getFlows(@PathVariable String projectId) {
        var index = flowService.getFlowIndex(projectId);
        List<FlowIndexInfo> flows = index.getFlows() != null ? List.copyOf(index.getFlows().values()) : List.of();
        flows = flows.stream()
                .sorted(Comparator.comparing(FlowIndexInfo::getUpdateTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
        return AjaxResult.success(flows);
    }

    @GetMapping("/{projectId}/noLoop")
    public AjaxResult<List<FlowIndexInfo>> getNoLoopFlows(@PathVariable String projectId) {
        var index = flowService.getFlowIndexNoLoop(projectId);
        List<FlowIndexInfo> flows = index.getFlows() != null ? List.copyOf(index.getFlows().values()) : List.of();
        flows = flows.stream()
                .sorted(Comparator.comparing(FlowIndexInfo::getUpdateTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
        return AjaxResult.success(flows);
    }

    @GetMapping("/{projectId}/{flowId}")
    public AjaxResult<FlowDefinition> getFlow(@PathVariable String projectId, @PathVariable String flowId) {
        try {
            FlowDefinition flow = flowService.getFlow(projectId, flowId);
            return AjaxResult.success(flow);
        } catch (FlowException e) {
            return AjaxResult.flowNotFound(flowId);
        }
    }

    @DeleteMapping("/{projectId}/{flowId}")
    public AjaxResult<Void> deleteFlow(@PathVariable String projectId, @PathVariable String flowId) {
        boolean deleted = flowService.deleteFlow(projectId, flowId);
        if (!deleted) {
            return AjaxResult.flowNotFound(flowId);
        }
        return AjaxResult.success("流程删除成功");
    }

    @GetMapping("/nodes")
    public AjaxResult<NodeDefinitionService.NodeDefinitionSimpleResponse> getNodeList() {
        NodeDefinitionService.NodeDefinitionSimpleResponse response = nodeDefinitionService.getSimpleNodeList();
        return AjaxResult.success(response);
    }

    @GetMapping("/nodes/detail")
    public AjaxResult<NodeDefinitionService.NodeDefinitionResponse> getNodeDetailList() {
        NodeDefinitionService.NodeDefinitionResponse response = nodeDefinitionService.getAllNodeDefinitions();
        return AjaxResult.success(response);
    }

    @GetMapping("/{projectId}/{flowId}/nodes")
    public AjaxResult<List<NodeInfo>> getFlowNodes(@PathVariable String projectId, @PathVariable String flowId) {
        List<NodeInfo> nodes = flowService.getFlowNodes(projectId, flowId);
        return AjaxResult.success(nodes);
    }

    @GetMapping("/{projectId}/{flowId}/{seq}/outputs")
    public AjaxResult<List<NodeOutputInfo>> getNodeOutputs(@PathVariable String projectId,
                                                          @PathVariable String flowId,
                                                          @PathVariable Integer seq) {
        List<NodeOutputInfo> outputs = flowService.getNodeOutputs(projectId, flowId, seq);
        return AjaxResult.success(outputs);
    }

    @PostMapping("/{projectId}/{flowId}/trigger")
    public AjaxResult<Map<String, Object>> trigger(@PathVariable String projectId, @PathVariable String flowId,
                                      @RequestBody(required = false) Map<String, Object> inputs) {
        try {
            flowService.validateNonLoopFlow(projectId, flowId);
            FlowExecutionContext ctx = flowScheduler.scheduleAsync(projectId, flowId, inputs);
            return AjaxResult.success(Map.of(
                "executionId", ctx.getExecutionId(),
                "status", ctx.getStatus()
            ));
        } catch (IllegalArgumentException e) {
            return AjaxResult.error(e.getMessage());
        } catch (FlowException e) {
            return AjaxResult.error(e.getCode(), e.getMessage());
        }
    }

    @PostMapping("/{projectId}/{flowId}/call")
    public AjaxResult<Map<String, Object>> call(@PathVariable String projectId, @PathVariable String flowId,
                                    @RequestBody(required = false) Map<String, Object> inputs) {
        try {
            flowService.validateNonLoopFlow(projectId, flowId);
            FlowExecutionContext ctx = flowScheduler.scheduleSync(projectId, flowId, inputs);
            Map<String, Object> result = Map.of(
                "executionId", ctx.getExecutionId(),
                "status", ctx.getStatus(),
                "duration", ctx.getDuration(),
                "result", ctx.getResult() != null ? ctx.getResult() : "",
                "error", ctx.getErrorMessage() != null ? ctx.getErrorMessage() : ""
            );
            return ctx.isSuccess() ? AjaxResult.success("执行成功", result) : AjaxResult.error("执行失败", result);
        } catch (IllegalArgumentException e) {
            return AjaxResult.error(e.getMessage());
        } catch (FlowException e) {
            return AjaxResult.error(e.getCode(), e.getMessage());
        }
    }

    @PostMapping("/{projectId}/{flowId}/stop")
    public AjaxResult<Map<String, String>> stop(@PathVariable String projectId, @PathVariable String flowId) {
        boolean stopped = flowScheduler.stopFlow(projectId, flowId);
        return AjaxResult.success(Map.of("message", stopped ? "停止请求已发送" : "流程未在执行"));
    }

    @PutMapping("/{projectId}/{flowId}/loop")
    public AjaxResult<FlowIndexInfo> setLoop(@PathVariable String projectId, @PathVariable String flowId,
                                        @RequestBody Map<String, Boolean> req) {
        Boolean loop = req.get("loop");
        if (loop == null) {
            return AjaxResult.error("缺少loop参数");
        }
        try {
            FlowIndexInfo info = flowService.setFlowLoop(projectId, flowId, loop);
            return AjaxResult.success(loop ? "已设置为循环执行" : "循环属性已关闭", info);
        } catch (FlowException e) {
            return AjaxResult.flowNotFound(flowId);
        }
    }
}
