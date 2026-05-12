package com.industrial.controller;

import com.industrial.common.AjaxResult;
import com.industrial.scheduler.FlowScheduler;
import com.industrial.service.ProjectService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 循环流程监听器控制器
 *
 * 提供三个接口用于控制项目的loop监听器：
 * 1. 开启项目loop监听器
 * 2. 关闭项目loop监听器
 * 3. 检测项目loop监听器状态
 */
@Slf4j
@RestController
@RequestMapping("/loop-listener")
@RequiredArgsConstructor
@Validated
@CrossOrigin(origins = "*")
public class LoopListenerController {

    private final FlowScheduler flowScheduler;
    private final ProjectService projectService;

    /**
     * 开启项目的loop监听器
     *
     * @param projectId 项目ID
     * @return 操作结果
     */
    @PostMapping("/start/{projectId}")
    public AjaxResult<Void> startLoopListener(@PathVariable @NotBlank String projectId) {
        log.info("开启loop监听器请求: projectId={}", projectId);

        if (!projectService.existsById(projectId)) {
            return AjaxResult.projectNotFound(projectId);
        }

        // 启动 FlowScheduler 的循环执行线程
        flowScheduler.startLoopListener(projectId);

        return AjaxResult.success("loop监听器已开启", null);
    }

    /**
     * 关闭项目的loop监听器
     *
     * 只有手动调用此接口才会关闭监听器。
     * 如果项目没有loop流程，FlowScheduler 会自动进入等待状态。
     *
     * @param projectId 项目ID
     * @return 操作结果
     */
    @PostMapping("/stop/{projectId}")
    public AjaxResult<Void> stopLoopListener(@PathVariable @NotBlank String projectId) {
        log.info("手动关闭loop监听器请求: projectId={}", projectId);

        if (!projectService.existsById(projectId)) {
            return AjaxResult.projectNotFound(projectId);
        }

        flowScheduler.stopLoopListener(projectId);
        return AjaxResult.success("loop监听器已关闭", null);
    }

    /**
     * 检测项目的loop监听器是否开启
     *
     * @param projectId 项目ID
     * @return 监听器状态
     */
    @GetMapping("/status/{projectId}")
    public AjaxResult<Boolean> getLoopListenerStatus(@PathVariable @NotBlank String projectId) {
        log.debug("检测loop监听器状态请求: projectId={}", projectId);

        if (!projectService.existsById(projectId)) {
            return AjaxResult.projectNotFound(projectId);
        }

        boolean isRunning = flowScheduler.isLoopRunning(projectId);
        return AjaxResult.success("查询成功", isRunning);
    }
}
