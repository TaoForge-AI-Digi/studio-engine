package com.industrial.service;

import com.industrial.common.exception.FlowException;
import com.industrial.config.FlowEngineConfig;
import com.industrial.model.FlowDefinition;
import com.industrial.model.FlowIndex;
import com.industrial.model.FlowIndexInfo;
import com.industrial.model.FlowNode;
import com.industrial.model.NodeInfo;
import com.industrial.model.NodeOutputInfo;
import com.industrial.model.VariableDefinition;
import com.industrial.repository.ProjectRepository;
import com.industrial.util.JsonFileReader;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FlowService {

    private final FlowEngineConfig config;
    private final ProjectRepository projectRepository;

    private final Map<String, CacheEntry<FlowDefinition>> flowDefinitionCache = new ConcurrentHashMap<>();
    private final Map<String, CacheEntry<FlowIndex>> flowIndexCache = new ConcurrentHashMap<>();

    private record CacheEntry<T>(T value, long accessTime, long fileLastModified, String path) {
        CacheEntry<T> withAccessTime(long accessTime) {
            return new CacheEntry<>(value, accessTime, fileLastModified, path);
        }
    }

    private long getTtlMillis() {
        return config.getFlowCacheTtlMinutes() * 60 * 1000L;
    }

    private long getIndexTtlMillis() {
        return config.getFlowIndexCacheTtlMinutes() * 60 * 1000L;
    }

    private boolean isExpired(CacheEntry<?> entry, long ttlMillis) {
        return System.currentTimeMillis() - entry.accessTime() > ttlMillis;
    }

    @PostConstruct
    public void init() {
        log.info("流程管理服务初始化完成，缓存配置: flowMaxSize={}, flowTtlMinutes={}, indexMaxSize={}, indexTtlMinutes={}",
                config.getFlowCacheMaxSize(), config.getFlowCacheTtlMinutes(),
                config.getFlowIndexCacheMaxSize(), config.getFlowIndexCacheTtlMinutes());
    }

    public FlowDefinition getFlow(String projectId, String flowId) {
        String cacheKey = cacheKey(projectId, flowId);
        int maxSize = config.getFlowCacheMaxSize();

        CacheEntry<FlowDefinition> entry = flowDefinitionCache.get(cacheKey);
        if (entry != null && !isFileChanged(entry) && !isExpired(entry, getTtlMillis())) {
            flowDefinitionCache.put(cacheKey, entry.withAccessTime(System.currentTimeMillis()));
            return entry.value();
        }

        evictIfNeeded(flowDefinitionCache, maxSize);

        return flowDefinitionCache.computeIfAbsent(cacheKey, key -> {
            String flowPath = config.getFlowPath(projectId, flowId);
            FlowDefinition definition = JsonFileReader.read(flowPath, FlowDefinition.class);
            if (definition == null) {
                throw FlowException.notFound(flowId, projectId);
            }
            return createFlowCacheEntry(definition, flowPath);
        }).value();
    }

    public Optional<FlowDefinition> findFlow(String projectId, String flowId) {
        try {
            return Optional.of(getFlow(projectId, flowId));
        } catch (FlowException e) {
            return Optional.empty();
        }
    }

    public FlowIndex getFlowIndex(String projectId) {
        int maxSize = config.getFlowIndexCacheMaxSize();

        CacheEntry<FlowIndex> entry = flowIndexCache.get(projectId);
        if (entry != null && !isIndexFileChanged(entry) && !isExpired(entry, getIndexTtlMillis())) {
            flowIndexCache.put(projectId, entry.withAccessTime(System.currentTimeMillis()));
            return entry.value();
        }

        evictIfNeeded(flowIndexCache, maxSize);

        return flowIndexCache.computeIfAbsent(projectId, id -> {
            String indexPath = config.getFlowIndexPath(id);
            FlowIndex index = JsonFileReader.read(indexPath, FlowIndex.class);
            if (index == null) {
                index = new FlowIndex();
                index.setFlows(new ConcurrentHashMap<>());
            }
            return createIndexCacheEntry(index, indexPath);
        }).value();
    }

    private boolean isFileChanged(CacheEntry<?> entry) {
        if (!config.isFileChangeDetectionEnabled()) {
            return false;
        }
        long currentModified = JsonFileReader.getLastModifiedTime(entry.path());
        return currentModified > 0 && currentModified != entry.fileLastModified();
    }

    private boolean isIndexFileChanged(CacheEntry<FlowIndex> entry) {
        return isFileChanged(entry);
    }

    private <T> void evictIfNeeded(Map<String, CacheEntry<T>> cache, int maxSize) {
        if (cache.size() >= maxSize) {
            cache.entrySet().stream()
                    .min(Comparator.comparingLong(e -> e.getValue().accessTime()))
                    .map(Map.Entry::getKey)
                    .ifPresent(cache::remove);
        }
    }

    public FlowIndex getFlowIndexNoLoop(String projectId) {
        FlowIndex index = getFlowIndex(projectId);
        FlowIndex noLoopIndex = new FlowIndex();
        noLoopIndex.setFlows(index.getFlows().entrySet().stream()
                .filter(entry -> !entry.getValue().isLoop())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
        return noLoopIndex;
    }

    public FlowIndexInfo getFlowIndexInfo(String projectId, String flowId) {
        FlowIndex index = getFlowIndex(projectId);
        FlowIndexInfo info = index.getFlows().get(flowId);
        if (info == null) {
            throw FlowException.notFound(flowId, projectId);
        }
        return info;
    }

    public Optional<FlowIndexInfo> findFlowIndexInfo(String projectId, String flowId) {
        try {
            return Optional.of(getFlowIndexInfo(projectId, flowId));
        } catch (FlowException e) {
            return Optional.empty();
        }
    }

    public void validateNonLoopFlow(String projectId, String flowId) {
        validateNonLoopFlow(projectId, flowId, List.of());
    }

    public void validateNonLoopFlow(String projectId, String flowId, List<String> callChain) {
        var flowIndexInfo = findFlowIndexInfo(projectId, flowId);
        if (flowIndexInfo.isEmpty()) {
            throw FlowException.notFound(flowId, projectId);
        }
        if (flowIndexInfo.get().isLoop()) {
            throw FlowException.loopNotAllowed(flowId, "循环流程由系统自动循环执行");
        }
        if (callChain != null && callChain.contains(flowId)) {
            throw FlowException.circularCall(flowId, callChain);
        }
    }

    public void validateCallChain(String targetFlowId, List<String> callChain) {
        if (callChain != null && callChain.contains(targetFlowId)) {
            throw FlowException.circularCall(targetFlowId, callChain);
        }
    }

    public Map<String, FlowIndexInfo> getLoopFlowsFromDisk(String projectId) {
        String indexPath = config.getFlowIndexPath(projectId);
        FlowIndex index = JsonFileReader.read(indexPath, FlowIndex.class);
        if (index == null || index.getFlows() == null) {
            return Map.of();
        }
        return index.getFlows().entrySet().stream()
                .filter(entry -> entry.getValue().isLoop())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public FlowIndexInfo saveFlow(String projectId, String flowId, String name, String desc,
                                   Boolean loop, Boolean enabled, Object nodes) {
        FlowDefinition definition = getOrCreateFlowDefinition(projectId, flowId);

        definition.setName(name);
        definition.setDescription(desc);
        if (enabled != null) {
            definition.setEnabled(enabled);
        }
        definition.setUpdateTime(System.currentTimeMillis());

        if (nodes != null) {
            definition.setNodes(parseNodes(nodes));
        }

        saveFlowDefinition(projectId, flowId, definition);
        FlowIndexInfo indexInfo = getOrCreateFlowIndexInfo(projectId, flowId, name, desc, loop);
        addToFlowIndex(projectId, flowId, indexInfo);

        log.info("流程保存成功: projectId={}, flowId={}", projectId, flowId);
        return indexInfo;
    }

    private FlowDefinition getOrCreateFlowDefinition(String projectId, String flowId) {
        try {
            return getFlow(projectId, flowId);
        } catch (FlowException e) {
            FlowDefinition definition = new FlowDefinition();
            definition.setId(flowId);
            definition.setCreateTime(System.currentTimeMillis());
            return definition;
        }
    }

    private void saveFlowDefinition(String projectId, String flowId, FlowDefinition definition) {
        String flowPath = config.getFlowPath(projectId, flowId);
        JsonFileReader.write(flowPath, definition);
        String cacheKey = cacheKey(projectId, flowId);
        flowDefinitionCache.put(cacheKey, createFlowCacheEntry(definition, flowPath));
    }

    private FlowIndexInfo getOrCreateFlowIndexInfo(String projectId, String flowId, String name, String desc, Boolean loop) {
        try {
            FlowIndexInfo info = getFlowIndexInfo(projectId, flowId);
            info.setName(name);
            info.setDesc(desc);
            if (loop != null) {
                info.setLoop(loop);
            }
            info.setUpdateTime(System.currentTimeMillis());
            return info;
        } catch (FlowException e) {
            FlowIndexInfo info = new FlowIndexInfo();
            info.setId(flowId);
            info.setName(name);
            info.setDesc(desc);
            info.setLoop(loop != null ? loop : false);
            info.setCreateTime(System.currentTimeMillis());
            info.setUpdateTime(System.currentTimeMillis());
            return info;
        }
    }

    private List<FlowNode> parseNodes(Object nodes) {
        if (nodes == null) {
            return List.of();
        }
        String json = nodes instanceof List ? JSON.toJSONString(nodes) : nodes.toString();
        return JSON.parseArray(json, FlowNode.class);
    }

    public FlowIndexInfo createFlow(String projectId, String name, String desc, boolean loop, boolean enabled, Object nodes) {
        if (!projectRepository.existsById(projectId)) {
            throw FlowException.notFound("项目不存在: " + projectId);
        }

        String flowId = UUID.randomUUID().toString().replace("-", "");
        long currentTime = System.currentTimeMillis();

        FlowDefinition definition = new FlowDefinition();
        definition.setId(flowId);
        definition.setName(name);
        definition.setDescription(desc);
        definition.setEnabled(enabled);
        definition.setCreateTime(currentTime);
        definition.setUpdateTime(currentTime);
        definition.setNodes(nodes != null ? parseNodes(nodes) : List.of());

        saveFlowDefinition(projectId, flowId, definition);

        FlowIndexInfo indexInfo = new FlowIndexInfo();
        indexInfo.setId(flowId);
        indexInfo.setName(name);
        indexInfo.setDesc(desc);
        indexInfo.setLoop(loop);
        indexInfo.setCreateTime(currentTime);
        indexInfo.setUpdateTime(currentTime);

        addToFlowIndex(projectId, flowId, indexInfo);

        log.info("流程创建成功: projectId={}, flowId={}, name={}", projectId, flowId, name);
        return indexInfo;
    }

    public FlowIndexInfo importFlow(String projectId, MultipartFile file) {
        if (!projectRepository.existsById(projectId)) {
            throw FlowException.notFound("项目不存在: " + projectId);
        }

        if (file == null || file.isEmpty()) {
            throw com.industrial.common.BizException.validateFailed("导入文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".json")) {
            throw com.industrial.common.BizException.validateFailed("只支持导入 JSON 格式文件");
        }

        String flowId = originalFilename;
        if (flowId.toLowerCase().endsWith(".json")) {
            flowId = flowId.substring(0, flowId.length() - 5);
        }

        if (flowExists(projectId, flowId)) {
            throw com.industrial.common.BizException.validateFailed("流程已存在: " + flowId);
        }

        String jsonContent;
        try {
            jsonContent = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw FlowException.recordReadFailed("读取上传文件失败", e);
        }

        FlowDefinition definition = JSON.parseObject(jsonContent, FlowDefinition.class);
        if (definition == null) {
            throw com.industrial.common.BizException.validateFailed("JSON 格式无效，无法解析流程定义");
        }

        long currentTime = System.currentTimeMillis();
        definition.setId(flowId);
        definition.setCreateTime(currentTime);
        definition.setUpdateTime(currentTime);
        definition.setNodes(definition.getNodes() != null ? definition.getNodes() : List.of());

        saveFlowDefinition(projectId, flowId, definition);

        FlowIndexInfo indexInfo = new FlowIndexInfo();
        indexInfo.setId(flowId);
        indexInfo.setName(definition.getName() != null ? definition.getName() : "未命名流程");
        indexInfo.setDesc(definition.getDescription());
        indexInfo.setLoop(false);
        indexInfo.setCreateTime(currentTime);
        indexInfo.setUpdateTime(currentTime);

        addToFlowIndex(projectId, flowId, indexInfo);

        log.info("流程导入成功: projectId={}, flowId={}, name={}, originalFile={}",
                projectId, flowId, indexInfo.getName(), originalFilename);
        return indexInfo;
    }

    private void addToFlowIndex(String projectId, String flowId, FlowIndexInfo info) {
        FlowIndex index = getFlowIndex(projectId);
        if (index.getFlows() == null) {
            index.setFlows(new ConcurrentHashMap<>());
        }
        index.getFlows().put(flowId, info);
        saveFlowIndex(projectId);
        projectRepository.updateFlowCount(projectId, index.getFlows().size());
    }

    private void saveFlowIndex(String projectId) {
        FlowIndex index = getFlowIndex(projectId);
        if (index != null) {
            String indexPath = config.getFlowIndexPath(projectId);
            JsonFileReader.write(indexPath, index);
            flowIndexCache.put(projectId, createIndexCacheEntry(index, indexPath));
        }
    }

    public FlowIndexInfo setFlowLoop(String projectId, String flowId, boolean loop) {
        FlowIndexInfo info = getFlowIndexInfo(projectId, flowId);
        info.setLoop(loop);
        info.setUpdateTime(System.currentTimeMillis());
        saveFlowIndex(projectId);
        log.info("流程循环设置已更新: projectId={}, flowId={}, loop={}", projectId, flowId, loop);
        return info;
    }

    public boolean deleteFlow(String projectId, String flowId) {
        String flowPath = config.getFlowPath(projectId, flowId);
        boolean fileDeleted = JsonFileReader.delete(flowPath);

        String cacheKey = cacheKey(projectId, flowId);
        flowDefinitionCache.remove(cacheKey);

        FlowIndex index = getFlowIndex(projectId);
        if (index != null && index.getFlows() != null) {
            FlowIndexInfo removed = index.getFlows().remove(flowId);
            if (removed != null) {
                String indexPath = config.getFlowIndexPath(projectId);
                JsonFileReader.write(indexPath, index);
                flowIndexCache.put(projectId, createIndexCacheEntry(index, indexPath));
                projectRepository.updateFlowCount(projectId, index.getFlows().size());
                log.info("流程已删除: projectId={}, flowId={}", projectId, flowId);
            }
        }

        return fileDeleted;
    }

    public boolean flowExists(String projectId, String flowId) {
        String cacheKey = cacheKey(projectId, flowId);
        return flowDefinitionCache.containsKey(cacheKey) || 
               JsonFileReader.exists(config.getFlowPath(projectId, flowId));
    }

    public List<NodeInfo> getFlowNodes(String projectId, String flowId) {
        FlowDefinition flow = getFlow(projectId, flowId);
        if (flow.getNodes() == null) {
            return List.of();
        }
        return flow.getNodes().stream()
                .map(node -> new NodeInfo(node.getSeq(), node.getNodeId(), node.getName()))
                .sorted(Comparator.comparingInt(n -> n.getSeq() != null ? n.getSeq() : 0))
                .collect(Collectors.toList());
    }

    public List<NodeOutputInfo> getNodeOutputs(String projectId, String flowId, Integer seq) {
        FlowDefinition flow = getFlow(projectId, flowId);
        FlowNode node = flow.findNodeBySeq(seq);
        if (node == null) {
            throw FlowException.notFound("节点不存在: seq=" + seq);
        }
        Map<String, VariableDefinition> outputs = node.getOutputs();
        if (outputs == null || outputs.isEmpty()) {
            return List.of();
        }
        return outputs.entrySet().stream()
                .map(entry -> NodeOutputInfo.fromVariable(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

    private <T> CacheEntry<T> createFlowCacheEntry(T definition, String flowPath) {
        return new CacheEntry<>(definition, System.currentTimeMillis(), JsonFileReader.getLastModifiedTime(flowPath), flowPath);
    }

    private <T> CacheEntry<T> createIndexCacheEntry(T index, String indexPath) {
        return new CacheEntry<>(index, System.currentTimeMillis(), JsonFileReader.getLastModifiedTime(indexPath), indexPath);
    }

    private String cacheKey(String projectId, String flowId) {
        return projectId + "_" + flowId;
    }
}
