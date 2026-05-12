package com.industrial.ui.repository;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.industrial.ui.entity.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 页面仓库
 */
@Slf4j
@Repository
public class PageRepository {

    private final Path pagesBaseFolder;

    public PageRepository(@Value("${app.data.path:./data}") String dataPath) {
        this.pagesBaseFolder = Paths.get(dataPath).toAbsolutePath();
    }

    private Path getProjectFolder(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("Project ID cannot be null or empty");
        }
        return pagesBaseFolder.resolve("projects").resolve(projectId).resolve("frontends");
    }

    private Path getPageFile(String projectId, String id) {
        return getProjectFolder(projectId).resolve(id + ".json");
    }

    public void init(String projectId) {
        try {
            Path projectFolder = getProjectFolder(projectId);
            if (!Files.exists(projectFolder)) {
                Files.createDirectories(projectFolder);
            }
        } catch (IOException e) {
            log.error("初始化页面基础目录失败", e);
        }
    }

    private void ensureInitialized(String projectId) {
        Path projectFolder = getProjectFolder(projectId);
        if (!Files.exists(projectFolder)) {
            try {
                Files.createDirectories(projectFolder);
            } catch (IOException e) {
                log.error("创建项目目录失败: {}", projectId, e);
                throw new RuntimeException("创建项目目录失败", e);
            }
        }
    }

    public Page save(String projectId, Page page) {
        if (projectId == null || projectId.isEmpty()) {
            throw new IllegalArgumentException("Project ID cannot be null or empty");
        }
        ensureInitialized(projectId);
        try {
            if (page.getId() == null || page.getId().isEmpty()) {
                page.setId(UUID.randomUUID().toString().replace("-", ""));
                page.onCreate();
            }

            page.onUpdate();

            Path file = getPageFile(projectId, page.getId());
            String json = JSON.toJSONString(page, SerializerFeature.WriteDateUseDateFormat);
            Files.writeString(file, json);
            return page;
        } catch (IOException e) {
            log.error("保存页面失败: project={}, id={}", projectId, page.getId(), e);
            throw new RuntimeException("保存页面失败", e);
        }
    }

    public Optional<Page> findById(String projectId, String id) {
        ensureInitialized(projectId);
        Path file = getPageFile(projectId, id);
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            String content = Files.readString(file);
            return Optional.of(JSON.parseObject(content, Page.class));
        } catch (Exception e) {
            log.error("读取页面失败: project={}, id={}", projectId, id, e);
            return Optional.empty();
        }
    }

    public List<Page> findAll(String projectId) {
        ensureInitialized(projectId);
        try {
            Path projectFolder = getProjectFolder(projectId);
            if (!Files.exists(projectFolder)) {
                return Collections.emptyList();
            }
            return Files.list(projectFolder)
                    .filter(p -> p.toString().endsWith(".json"))
                    .map(p -> {
                        try {
                            String content = Files.readString(p);
                            return JSON.parseObject(content, Page.class);
                        } catch (Exception e) {
                            return null;
                        }
                    })
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error("读取页面列表失败: project={}", projectId, e);
            return Collections.emptyList();
        }
    }

    public void deleteById(String projectId, String id) {
        ensureInitialized(projectId);
        Path file = getPageFile(projectId, id);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.error("删除页面失败: project={}, id={}", projectId, id, e);
        }
    }
}
