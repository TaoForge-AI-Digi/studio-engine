package com.industrial.repository;

import com.alibaba.fastjson2.JSON;
import com.industrial.config.FlowEngineConfig;
import com.industrial.model.domain.Project;
import com.industrial.model.domain.ProjectIndexVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 项目仓库
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ProjectRepository {

    private final FlowEngineConfig config;

    private Path projectsBaseFolder;

    /**
     * 项目缓存
     * key: projectId, value: Project
     */
    private final Map<String, Project> projectCache = new ConcurrentHashMap<>();

    /**
     * 项目目录修改时间缓存
     * key: projectId, value: 最后检测到的目录修改时间
     */
    private final Map<String, Long> projectDirMtimeCache = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        projectsBaseFolder = Path.of(config.getDataPath());
        loadAllProjects();
    }

    /**
     * 加载所有项目到缓存
     */
    private void loadAllProjects() {
        try {
            if (!Files.exists(projectsBaseFolder)) {
                Files.createDirectories(projectsBaseFolder);
                return;
            }
            Files.list(projectsBaseFolder)
                    .filter(Files::isDirectory)
                    .forEach(dir -> {
                        String projectId = dir.getFileName().toString();
                        loadProject(projectId);
                    });
            log.info("已加载 {} 个项目到缓存", projectCache.size());
        } catch (IOException e) {
            log.error("加载项目失败", e);
        }
    }

    /**
     * 加载单个项目
     */
    private void loadProject(String projectId) {
        Path projectInfoFile = projectsBaseFolder.resolve(projectId).resolve("project.json");
        if (Files.exists(projectInfoFile)) {
            try {
                String content = Files.readString(projectInfoFile);
                Project project = JSON.parseObject(content, Project.class);
                projectCache.put(projectId, project);
                // 更新目录修改时间缓存
                projectDirMtimeCache.put(projectId, getProjectDirMtime(projectId));
            } catch (Exception e) {
                log.error("加载项目失败: {}", projectId, e);
            }
        }
    }

    /**
     * 获取项目目录的最后修改时间
     */
    private long getProjectDirMtime(String projectId) {
        Path projectDir = projectsBaseFolder.resolve(projectId);
        try {
            return Files.getLastModifiedTime(projectDir).toMillis();
        } catch (IOException e) {
            return 0L;
        }
    }

    /**
     * 同步新增的项目（惰性检测）
     * 在查询时自动检测并加载新增的项目目录
     */
    public void syncNewProjects() {
        try {
            if (!Files.exists(projectsBaseFolder)) {
                return;
            }
            
            Files.list(projectsBaseFolder)
                    .filter(Files::isDirectory)
                    .forEach(dir -> {
                        String projectId = dir.getFileName().toString();
                        // 如果缓存中没有，或者项目目录有新的修改
                        if (!projectCache.containsKey(projectId) || hasProjectDirChanged(projectId)) {
                            if (!projectCache.containsKey(projectId)) {
                                log.info("检测到新项目: {}", projectId);
                            } else {
                                log.debug("项目目录有变化，重新加载: {}", projectId);
                            }
                            loadProject(projectId);
                        }
                    });
        } catch (IOException e) {
            log.error("同步新项目失败", e);
        }
    }

    /**
     * 检查项目目录是否有变化
     */
    private boolean hasProjectDirChanged(String projectId) {
        long cachedMtime = projectDirMtimeCache.getOrDefault(projectId, 0L);
        long currentMtime = getProjectDirMtime(projectId);
        return currentMtime > cachedMtime;
    }

    /**
     * 获取项目信息文件路径
     */
    private Path getProjectInfoFile(String projectId) {
        return projectsBaseFolder.resolve(projectId).resolve("project.json");
    }

    // ==================== CRUD 操作 ====================

    /**
     * 查询所有项目（按更新时间倒序）
     * 查询时自动同步新增的项目
     */
    public List<Project> findAll() {
        syncNewProjects();
        return projectCache.values().stream()
                .sorted(Comparator.comparing(Project::getUpdated, 
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    /**
     * 根据ID查询项目
     */
    public Optional<Project> findById(String id) {
        Project project = projectCache.get(id);
        if (project == null) {
            loadProject(id);
            project = projectCache.get(id);
        }
        return Optional.ofNullable(project);
    }

    /**
     * 检查项目是否存在
     */
    public boolean existsById(String id) {
        if (projectCache.containsKey(id)) {
            return true;
        }
        return Files.exists(getProjectInfoFile(id));
    }

    /**
     * 保存项目
     */
    public Project save(Project project) {
        if (project.getId() == null || project.getId().isBlank()) {
            throw new IllegalArgumentException("项目ID不能为空");
        }

        // 如果是新项目，设置创建时间
        boolean isNew = !projectCache.containsKey(project.getId());
        if (isNew) {
            project.onCreate();
        } else {
            project.onUpdate();
        }

        // 保存到文件
        try {
            Path projectDir = projectsBaseFolder.resolve(project.getId());
            Files.createDirectories(projectDir);
            String json = JSON.toJSONString(project);
            Files.writeString(getProjectInfoFile(project.getId()), json);
            projectCache.put(project.getId(), project);
            // 更新目录修改时间缓存
            projectDirMtimeCache.put(project.getId(), getProjectDirMtime(project.getId()));
            log.info("保存项目成功: id={}, name={}", project.getId(), project.getName());
            return project;
        } catch (IOException e) {
            log.error("保存项目失败: {}", project.getId(), e);
            throw new RuntimeException("保存项目失败", e);
        }
    }

    /**
     * 删除项目
     */
    public void deleteById(String id) {
        projectCache.remove(id);
        log.info("从缓存中移除项目: {}", id);
    }

    // ==================== 索引操作 ====================

    /**
     * 获取项目索引（按更新时间倒序）
     * 查询时自动同步新增的项目
     */
    public ProjectIndexVO getIndex() {
        syncNewProjects();
        List<ProjectIndexVO.ProjectSummary> summaries = projectCache.values().stream()
                .map(this::toSummary)
                .sorted(Comparator.comparing(ProjectIndexVO.ProjectSummary::getUpdated,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
        return ProjectIndexVO.builder()
                .projects(summaries)
                .total(summaries.size())
                .build();
    }

    /**
     * 将Project转换为ProjectSummary
     */
    private ProjectIndexVO.ProjectSummary toSummary(Project project) {
        return ProjectIndexVO.ProjectSummary.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .flowCount(project.getFlowCount())
                .updated(project.getUpdated())
                .build();
    }

    /**
     * 更新流程数量
     */
    public void updateFlowCount(String projectId, int flowCount) {
        findById(projectId).ifPresent(project -> {
            project.setFlowCount(flowCount);
            project.onUpdate();
            save(project);
        });
    }
}
