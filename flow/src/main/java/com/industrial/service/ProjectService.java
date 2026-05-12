package com.industrial.service;

import com.industrial.common.BizException;
import com.industrial.model.domain.Project;
import com.industrial.model.domain.ProjectIndexVO;
import com.industrial.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;

    @Value("${app.flow.data-path:./data/projects}")
    private String projectDataPath;

    @Transactional(readOnly = true)
    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    @Transactional(readOnly = true)
    public ProjectIndexVO getProjectIndex() {
        return projectRepository.getIndex();
    }

    @Transactional(readOnly = true)
    public Optional<Project> getProjectById(String id) {
        return projectRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public boolean existsById(String id) {
        return projectRepository.existsById(id);
    }

    @Transactional
    public Project createProject(Project project) {
        if (project.getId() == null || project.getId().isBlank()) {
           project.setId(UUID.randomUUID().toString().replace("-", ""));
        }
        if (projectRepository.existsById(project.getId())) {
            throw BizException.validateFailed("项目ID已存在: " + project.getId());
        }
        Project saved = projectRepository.save(project);
        log.info("创建项目: id={}, name={}", saved.getId(), saved.getName());
        return saved;
    }

    @Transactional
    public Project updateProject(String id, Project project) {
        Optional<Project> existing = projectRepository.findById(id);
        if (existing.isEmpty()) {
            throw BizException.projectNotFound(id);
        }
        Project existingProject = existing.get();
        if (project.getName() != null) {
            existingProject.setName(project.getName());
        }
        if (project.getDescription() != null) {
            existingProject.setDescription(project.getDescription());
        }
        return projectRepository.save(existingProject);
    }

    @Transactional
    public void deleteProject(String id) {
        if (!projectRepository.existsById(id)) {
            throw BizException.projectNotFound(id);
        }
        
        projectRepository.deleteById(id);
        deleteProjectPhysicalFiles(id);
        
        log.info("删除项目: id={}", id);
    }
    
    private void deleteProjectPhysicalFiles(String projectId) {
        Path projectDir = Paths.get(projectDataPath, projectId);
        if (Files.exists(projectDir)) {
            try {
                Files.walk(projectDir)
                     .sorted((a, b) -> b.compareTo(a))
                     .forEach(path -> {
                         try {
                             Files.delete(path);
                         } catch (IOException e) {
                             log.warn("删除文件失败: {}", path, e);
                         }
                     });
                log.info("已删除项目物理文件: {}", projectDir);
            } catch (IOException e) {
                log.error("删除项目物理文件失败: {}", projectDir, e);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<Project> searchProjects(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProjects();
        }
        String lowerKeyword = keyword.toLowerCase();
        return projectRepository.findAll().stream()
                .filter(p -> (p.getName() != null && p.getName().toLowerCase().contains(lowerKeyword)) ||
                        (p.getDescription() != null && p.getDescription().toLowerCase().contains(lowerKeyword)))
                .collect(Collectors.toList());
    }

    public void updateFlowCount(String projectId, int flowCount) {
        projectRepository.updateFlowCount(projectId, flowCount);
    }
}
