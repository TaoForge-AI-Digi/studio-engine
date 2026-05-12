package com.industrial.controller;

import com.industrial.common.AjaxResult;
import com.industrial.model.domain.Project;
import com.industrial.model.domain.ProjectIndexVO;
import com.industrial.service.ProjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 项目管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/project")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ProjectController {

    private final ProjectService projectService;

    /**
     * 获取项目索引列表
     */
    @GetMapping("/index")
    public AjaxResult<ProjectIndexVO> getProjectIndex() {
        ProjectIndexVO index = projectService.getProjectIndex();
        return AjaxResult.success(index);
    }

    /**
     * 获取所有项目
     */
    @GetMapping
    public AjaxResult<List<Project>> getAllProjects() {
        List<Project> projects = projectService.getAllProjects();
        return AjaxResult.success(projects);
    }

    /**
     * 获取项目详情
     */
    @GetMapping("/{id}")
    public AjaxResult<Project> getProjectById(@PathVariable String id) {
        return projectService.getProjectById(id)
                .<AjaxResult<Project>>map(AjaxResult::success)
                .orElseGet(() -> AjaxResult.projectNotFound(id));
    }

    /**
     * 创建项目
     */
    @PostMapping
    public AjaxResult<Project> createProject(@RequestBody Project project) {
        Project created = projectService.createProject(project);
        return AjaxResult.success("创建项目成功", created);
    }

    /**
     * 更新项目
     */
    @PutMapping("/{id}")
    public AjaxResult<Project> updateProject(@PathVariable String id,
                                              @RequestBody Project project) {
        Project updated = projectService.updateProject(id, project);
        return AjaxResult.success("更新项目成功", updated);
    }

    /**
     * 删除项目
     */
    @DeleteMapping("/{id}")
    public AjaxResult<Void> deleteProject(@PathVariable String id) {
        projectService.deleteProject(id);
        return AjaxResult.success("删除项目成功");
    }
}
