package com.industrial.scheduler;


import com.industrial.config.FlowEngineConfig;
import com.industrial.model.FlowIndexInfo;
import com.industrial.service.FlowService;
import com.industrial.util.JsonFileReader;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.*;
import java.util.Map;
import java.util.concurrent.*;

/**
 * 循环流程监听器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoopFlowListener {

    private final FlowEngineConfig config;
    private final FlowService flowService;
    private final FlowScheduler flowScheduler;

    private volatile Thread listenerThread;
    private final ScheduledExecutorService listenerExecutor = Executors.newScheduledThreadPool(1);
    private volatile boolean stopFlag = false;
    private final Map<String, Boolean> watchedProjects = new ConcurrentHashMap<>();

    /**
     * 手动启动监听器
     * 不再在程序启动时自动启动，由前端通过API控制
     */
    public void init() {
        JsonFileReader.ensureDirectoryExists(config.getDataPath());
        startListening();
    }

    public void startListening() {
        if (listenerThread != null && listenerThread.isAlive()) {
            log.warn("监听器已在运行");
            return;
        }

        stopFlag = false;
        listenerThread = new Thread(this::run, "loop-flow-listener");
        listenerThread.setDaemon(true);
        listenerThread.start();

        log.info("循环流程监听器已启动");
    }

    @PreDestroy
    public void stopListening() {
        stopFlag = true;

        if (listenerThread != null) {
            listenerThread.interrupt();
            listenerThread = null;
        }

        listenerExecutor.shutdown();
        flowScheduler.stopAllLoopExecution();

        log.info("循环流程监听器已停止");
    }

    private void run() {
        long checkInterval = config.getLoopCheckInterval();
        log.info("循环流程监听器启动，检查间隔: {}ms", checkInterval);

        // 启动时立即检查一次
        checkLoopFlows();

        while (!stopFlag) {
            try {
                checkLoopFlows();
                Thread.sleep(checkInterval);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("监听异常: {}", e.getMessage(), e);
                try {
                    Thread.sleep(checkInterval);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void checkLoopFlows() {
        String dataPath = config.getDataPath();

        try {
            File dataDir = new File(dataPath);
            if (!dataDir.exists() || !dataDir.isDirectory()) {
                return;
            }

            File[] projectDirs = dataDir.listFiles(File::isDirectory);
            if (projectDirs == null) {
                return;
            }

            for (File projectDir : projectDirs) {
                String projectId = projectDir.getName();

                if ("project_index.json".equals(projectId) || projectId.startsWith(".")) {
                    continue;
                }

                checkProjectLoopFlows(projectId);
            }

        } catch (Exception e) {
            log.error("检查循环流程失败: {}", e.getMessage());
        }
    }

    private void checkProjectLoopFlows(String projectId) {
        String flowIndexPath = config.getFlowIndexPath(projectId);
        Path path = Paths.get(flowIndexPath);

        if (!Files.exists(path)) {
            return;
        }

        try {
            // 直接从磁盘读取，避免缓存干扰
            Map<String, FlowIndexInfo> loopFlows = flowService.getLoopFlowsFromDisk(projectId);

            if (!loopFlows.isEmpty()) {
                boolean isAlreadyWatching = watchedProjects.getOrDefault(projectId, false);

                if (!isAlreadyWatching) {
                    // 项目有循环流程但尚未被监听，启动新的监听
                    log.info("检测到项目有循环流程，启动监听: projectId={}", projectId);
                    flowScheduler.startLoopListener(projectId);
                    watchedProjects.put(projectId, true);
                }

                // 通知监听线程有新循环流程
                flowScheduler.notifyLoopFlowsAvailable(projectId);
            }
            // 注意：不再检查无loop流程的情况
            // 如果没有loop流程，FlowScheduler 会自动进入等待状态
            // 监听器本身不会停止，只有手动调用关闭接口才会停止

        } catch (Exception e) {
            log.error("检查项目循环流程失败: projectId={}, error={}", projectId, e.getMessage());
        }
    }

    public void refresh() {
        watchedProjects.clear();
        log.info("循环流程监听已刷新");
    }
}
