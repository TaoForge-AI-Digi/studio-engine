package com.industrial.variable.repository;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.industrial.variable.entity.GlobalVariable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 全局变量存储库
 */
@Slf4j
@Repository
public class GlobalVariableRepository {

    private static final Pattern NANOS_PATTERN = Pattern.compile(
            "(\"\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.)(\\d{7,})(-?\")?"
    );

    private final Path variablesBaseFolder;

    public GlobalVariableRepository(@Value("${app.data.path:./data}") String dataPath) {
        this.variablesBaseFolder = Paths.get(dataPath).toAbsolutePath();
    }

    private Path getProjectFolder(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("Project ID cannot be null or empty");
        }
        return variablesBaseFolder.resolve("projects").resolve(projectId).resolve("variables");
    }

    private Path getVariableFile(String projectId, String id) {
        return getProjectFolder(projectId).resolve(id + ".json");
    }

    public void init(String projectId) {
        try {
            Path projectFolder = getProjectFolder(projectId);
            if (!Files.exists(projectFolder)) {
                Files.createDirectories(projectFolder);
            }
        } catch (IOException e) {
            log.error("初始化变量基础目录失败", e);
            throw new RuntimeException("Failed to initialize variables base directory", e);
        }
    }

    private void ensureInitialized(String projectId) {
        Path projectFolder = getProjectFolder(projectId);
        if (!Files.exists(projectFolder)) {
            try {
                Files.createDirectories(projectFolder);
            } catch (IOException e) {
                log.error("为项目 {} 创建目录失败", projectId, e);
                throw new RuntimeException("Failed to create project directory", e);
            }
        }
    }

    public List<GlobalVariable> findAll(String projectId) {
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
                            content = normalizeDateTimeFormat(content);
                            return JSON.parseObject(content, GlobalVariable.class);
                        } catch (Exception e) {
                            log.error("解析变量文件失败: {}", p, e);
                            return null;
                        }
                    })
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error("查询项目 {} 的所有变量失败", projectId, e);
            return Collections.emptyList();
        }
    }

    public Optional<GlobalVariable> findByName(String projectId, String name) {
        return findAll(projectId).stream()
                .filter(v -> name.equals(v.getName()))
                .findFirst();
    }

    public Optional<GlobalVariable> findById(String projectId, String id) {
        return findAll(projectId).stream()
                .filter(v -> id.equals(v.getId()))
                .findFirst();
    }

    public boolean existsById(String projectId, String id) {
        ensureInitialized(projectId);
        return Files.exists(getVariableFile(projectId, id));
    }

    public List<GlobalVariable> findByEnabled(String projectId, Boolean enabled) {
        return findAll(projectId).stream()
                .filter(v -> enabled.equals(v.getEnabled()))
                .collect(Collectors.toList());
    }

    public List<GlobalVariable> findByDataType(String projectId, String dataType) {
        return findAll(projectId).stream()
                .filter(v -> dataType.equals(v.getDataType()))
                .collect(Collectors.toList());
    }

    public List<GlobalVariable> findByEditable(String projectId, Boolean editable) {
        return findAll(projectId).stream()
                .filter(v -> editable.equals(v.getEditable()))
                .collect(Collectors.toList());
    }

    public void updateCurrentValue(String projectId, String name, String value) {
        findById(projectId, name).ifPresent(v -> {
            v.setCurrentValue(value);
            save(projectId, v);
        });
    }

    public GlobalVariable save(String projectId, GlobalVariable variable) {
        if (projectId == null || projectId.isEmpty()) {
            throw new IllegalArgumentException("Project ID cannot be null or empty");
        }
        ensureInitialized(projectId);
        try {
            if (variable.getName() == null || variable.getName().isEmpty()) {
                throw new IllegalArgumentException("Variable name cannot be null or empty");
            }
            if (variable.getId() == null || variable.getId().isEmpty()) {
                variable.setId(UUID.randomUUID().toString().replace("-", ""));
            }

            Path file = getVariableFile(projectId, variable.getId());
            String json = JSON.toJSONString(variable, SerializerFeature.WriteDateUseDateFormat);
            Files.writeString(file, json);

            return variable;
        } catch (IOException e) {
            log.error("保存变量失败: project={}, name={}", projectId, variable.getName(), e);
            throw new RuntimeException("Failed to save variable", e);
        }
    }

    public <S extends GlobalVariable> List<S> saveAll(String projectId, Iterable<S> entities) {
        List<S> result = new ArrayList<>();
        for (S entity : entities) {
            result.add((S) save(projectId, entity));
        }
        return result;
    }

    public void deleteById(String projectId, String name) {
        ensureInitialized(projectId);
        Path file = getVariableFile(projectId, name);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.error("删除变量失败: project={}, name={}", projectId, name, e);
            throw new RuntimeException("Failed to delete variable", e);
        }
    }

    public long count(String projectId) {
        ensureInitialized(projectId);
        try {
            Path projectFolder = getProjectFolder(projectId);
            if (!Files.exists(projectFolder)) {
                return 0;
            }
            return Files.list(projectFolder)
                    .filter(p -> p.toString().endsWith(".json"))
                    .count();
        } catch (IOException e) {
            log.error("统计项目 {} 的变量数量失败", projectId, e);
            return 0;
        }
    }

    public void deleteAll(String projectId) {
        ensureInitialized(projectId);
        try {
            Path projectFolder = getProjectFolder(projectId);
            if (!Files.exists(projectFolder)) {
                return;
            }
            Files.list(projectFolder)
                    .filter(p -> p.toString().endsWith(".json"))
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            log.error("删除变量文件失败: {}", p);
                        }
                    });
        } catch (IOException e) {
            log.error("清空项目 {} 的变量目录失败", projectId, e);
            throw new RuntimeException("Failed to clear variables directory", e);
        }
    }

    private String normalizeDateTimeFormat(String content) {
        if (content == null || !content.contains(".")) {
            return content;
        }
        Matcher matcher = NANOS_PATTERN.matcher(content);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String decimalPart = matcher.group(2);
            String suffix = matcher.group(3) != null ? matcher.group(3) : "";
            String truncated = decimalPart.substring(0, 6);
            matcher.appendReplacement(sb, matcher.group(1) + truncated + suffix);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
