package com.industrial.scheduler;

import com.industrial.config.FlowEngineConfig;
import com.industrial.constant.FlowConstants;
import com.industrial.context.FlowExecutionContext;
import com.industrial.engine.FlowExecutionEngine;
import com.industrial.model.FlowIndexInfo;
import com.industrial.service.FlowService;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
public class FlowScheduler {

    private final FlowExecutionEngine executionEngine;
    private final FlowService flowService;
    private final FlowEngineConfig config;
    private final ExecutorService schedulerExecutor;
    private final Map<String, LoopExecutionThread> loopThreads = new ConcurrentHashMap<>();

    public FlowScheduler(FlowExecutionEngine executionEngine,
                        FlowService flowService,
                        FlowEngineConfig config) {
        this.executionEngine = executionEngine;
        this.flowService = flowService;
        this.config = config;

        this.schedulerExecutor = new ThreadPoolExecutor(
            5, 10, 60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(100),
            r -> {
                Thread t = new Thread(r);
                t.setName("flow-scheduler-" + t.getId());
                t.setDaemon(true);
                return t;
            }
        );
    }

    @PreDestroy
    public void shutdown() {
        log.info("关闭流程调度器...");
        stopAllLoopExecution();

        schedulerExecutor.shutdown();
        try {
            if (!schedulerExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                schedulerExecutor.shutdownNow();
                if (!schedulerExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                    log.error("调度器线程池停止失败");
                }
            }
        } catch (InterruptedException e) {
            schedulerExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("流程调度器已关闭");
    }

    public FlowExecutionContext schedule(String projectId, String flowId,
                                         String triggerType, Map<String, Object> inputs) {
        return schedule(projectId, flowId, triggerType, inputs, null);
    }

    public FlowExecutionContext schedule(String projectId, String flowId,
                                         String triggerType, Map<String, Object> inputs,
                                         List<String> callChain) {
        if (triggerType == null) {
            triggerType = FlowConstants.TRIGGER_TYPE_TRIGGER;
        }

        return switch (triggerType) {
            case FlowConstants.TRIGGER_TYPE_LOOP -> scheduleLoop(projectId, flowId, inputs);
            case FlowConstants.TRIGGER_TYPE_CALL -> scheduleSync(projectId, flowId, inputs, callChain);
            default -> scheduleAsync(projectId, flowId, inputs, callChain);
        };
    }

    public FlowExecutionContext scheduleAsync(String projectId, String flowId, Map<String, Object> inputs) {
        return scheduleAsync(projectId, flowId, inputs, null);
    }

    public FlowExecutionContext scheduleAsync(String projectId, String flowId, Map<String, Object> inputs,
                                               List<String> callChain) {
        log.debug("异步触发流程: projectId={}, flowId={}, callChain={}", projectId, flowId, callChain);
        return executionEngine.executeAsync(projectId, flowId, FlowConstants.TRIGGER_TYPE_TRIGGER, inputs, callChain, null);
    }

    public FlowExecutionContext scheduleSync(String projectId, String flowId, Map<String, Object> inputs) {
        return scheduleSync(projectId, flowId, inputs, null);
    }

    public FlowExecutionContext scheduleSync(String projectId, String flowId, Map<String, Object> inputs,
                                             List<String> callChain) {
        return scheduleSync(projectId, flowId, inputs, callChain, null);
    }

    public FlowExecutionContext scheduleSync(String projectId, String flowId, Map<String, Object> inputs,
                                              List<String> callChain,
                                              FlowExecutionContext parentContext) {
        log.debug("同步调用流程: projectId={}, flowId={}, callChain={}, hasParentContext={}",
                projectId, flowId, callChain, parentContext != null);
        if (parentContext != null) {
            return executionEngine.executeSyncWithParent(projectId, flowId, FlowConstants.TRIGGER_TYPE_CALL, inputs, callChain, parentContext);
        }
        return executionEngine.executeSync(projectId, flowId, FlowConstants.TRIGGER_TYPE_CALL, inputs, callChain);
    }

    private FlowExecutionContext scheduleLoop(String projectId, String flowId, Map<String, Object> inputs) {
        log.debug("调度循环流程: projectId={}, flowId={}", projectId, flowId);
        return executionEngine.executeAsync(projectId, flowId, FlowConstants.TRIGGER_TYPE_LOOP, inputs, null, null);
    }

    public void startLoopListener(String projectId) {
        if (loopThreads.containsKey(projectId)) {
            log.warn("项目 {} 的循环执行监听器已存在", projectId);
            return;
        }
        LoopExecutionThread thread = new LoopExecutionThread(projectId);
        loopThreads.put(projectId, thread);
        thread.start();
        log.info("项目 {} 的循环执行监听器已启动", projectId);
    }

    public void stopLoopListener(String projectId) {
        LoopExecutionThread thread = loopThreads.remove(projectId);
        if (thread != null) {
            thread.stopRunning();
            log.info("项目 {} 的循环执行监听器已停止", projectId);
        }
    }

    public void notifyLoopFlowsAvailable(String projectId) {
        LoopExecutionThread thread = loopThreads.get(projectId);
        if (thread != null) {
            thread.notifyLoopFlowsAvailable();
            log.debug("已通知项目循环执行线程: projectId={}", projectId);
        }
    }

    public boolean isLoopRunning(String projectId) {
        LoopExecutionThread thread = loopThreads.get(projectId);
        return thread != null && thread.isRunning();
    }

    public void stopAllLoopExecution() {
        loopThreads.keySet().forEach(this::stopLoopListener);
        log.info("已停止所有循环执行");
    }

    public boolean stopFlow(String projectId, String flowId) {
        return executionEngine.stopFlow(projectId, flowId);
    }

    private long getLoopExecutionInterval() {
        return config.getLoopExecutionInterval();
    }

    private class LoopExecutionThread {
        private final String projectId;
        private final AtomicBoolean running = new AtomicBoolean(false);
        private volatile boolean shouldStop = false;
        private volatile Thread thread;
        private final Set<String> scheduledFlows = ConcurrentHashMap.newKeySet();
        private final Object lock = new Object();
        private volatile boolean hasLoopFlows = false;
        private final Semaphore executionSemaphore = new Semaphore(10);
        private volatile long lastScheduleTime = 0;
        private static final long MIN_SCHEDULE_INTERVAL_MS = 50;
        private volatile long lastCacheTime = 0;
        private static final long CACHE_INTERVAL_MS = 500;
        private volatile Map<String, FlowIndexInfo> cachedLoopFlows = null;

        LoopExecutionThread(String projectId) {
            this.projectId = projectId;
        }

        void start() {
            running.set(true);
            shouldStop = false;
            thread = new Thread(this::run, "flow-loop-" + projectId);
            thread.setDaemon(true);
            thread.start();
        }

        private Map<String, FlowIndexInfo> getLoopFlows() {
            long now = System.currentTimeMillis();
            if (cachedLoopFlows == null || (now - lastCacheTime) > CACHE_INTERVAL_MS) {
                cachedLoopFlows = flowService.getLoopFlowsFromDisk(projectId);
                lastCacheTime = now;
            }
            return cachedLoopFlows;
        }

        private void invalidateCache() {
            cachedLoopFlows = null;
        }

        void stopRunning() {
            shouldStop = true;
            running.set(false);
            synchronized (lock) {
                lock.notifyAll();
            }
        }

        void notifyLoopFlowsAvailable() {
            synchronized (lock) {
                hasLoopFlows = true;
                lock.notifyAll();
            }
        }

        boolean isRunning() {
            return running.get();
        }

        private void run() {
            log.info("循环执行线程启动: projectId={}", projectId);

            while (!shouldStop) {
                try {
                    Map<String, FlowIndexInfo> loopFlows = getLoopFlows();

                    if (loopFlows.isEmpty()) {
                        log.debug("项目 {} 没有循环流程，进入等待状态", projectId);
                        hasLoopFlows = false;
                        waitForLoopFlows();
                        continue;
                    }

                    for (Map.Entry<String, FlowIndexInfo> entry : loopFlows.entrySet()) {
                        String flowId = entry.getKey();
                        FlowIndexInfo info = entry.getValue();

                        if (!info.isLoop() || scheduledFlows.contains(flowId)) {
                            continue;
                        }
                        lastScheduleTime = System.currentTimeMillis();
                        scheduleLoopFlow(projectId, flowId);
                    }
                    // 自适应休眠：高频调度时减少休眠，低频时增加休眠
                    long now = System.currentTimeMillis();
                    if (now - lastScheduleTime < 100) {
                        Thread.sleep(50);
                    } else if (now - lastScheduleTime < 500) {
                        Thread.sleep(100);
                    } else {
                        Thread.sleep(200);
                    }

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    log.error("循环执行异常: projectId={}, error={}", projectId, e.getMessage());
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }

            scheduledFlows.clear();
            running.set(false);
            log.info("循环执行线程结束: projectId={}", projectId);
        }

        private void waitForLoopFlows() {
            synchronized (lock) {
                while (!hasLoopFlows && !shouldStop) {
                    try {
                        lock.wait(1000);
                        if (!hasLoopFlows) {
                            invalidateCache();
                            Map<String, FlowIndexInfo> loopFlows = getLoopFlows();
                            if (!loopFlows.isEmpty()) {
                                hasLoopFlows = true;
                                log.info("等待期间检测到循环流程: projectId={}", projectId);
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        private void scheduleLoopFlow(String projectId, String flowId) {
            if (shouldStop) {
                return;
            }

            if (!executionSemaphore.tryAcquire()) {
                log.debug("并发限制已达到，等待执行: projectId={}, flowId={}", projectId, flowId);
                return;
            }

            scheduledFlows.add(flowId);

            try {
                Map<String, FlowIndexInfo> loopFlows = getLoopFlows();
                FlowIndexInfo info = loopFlows.get(flowId);
                if (info == null || !info.isLoop()) {
                    scheduledFlows.remove(flowId);
                    executionSemaphore.release();
                    return;
                }

                log.debug("执行循环流程: projectId={}, flowId={}", projectId, flowId);
                executionEngine.executeAsync(projectId, flowId, FlowConstants.TRIGGER_TYPE_LOOP, null, null,
                        () -> {
                            try {
                                Thread.sleep(getLoopExecutionInterval());
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                            }
                            onFlowCompleted(projectId, flowId);
                        });

            } catch (Exception e) {
                log.error("循环流程调度异常: projectId={}, flowId={}, error={}", projectId, flowId, e.getMessage());
                scheduledFlows.remove(flowId);
                executionSemaphore.release();
            }
        }

        private void onFlowCompleted(String projectId, String flowId) {
            if (shouldStop) {
                scheduledFlows.remove(flowId);
                executionSemaphore.release();
                return;
            }

            Map<String, FlowIndexInfo> loopFlows = getLoopFlows();
            FlowIndexInfo info = loopFlows.get(flowId);

            if (info == null || !info.isLoop()) {
                log.debug("流程不再是循环流程，停止: projectId={}, flowId={}", projectId, flowId);
                scheduledFlows.remove(flowId);
                executionSemaphore.release();
                return;
            }

            log.debug("循环流程执行完成，重新调度: projectId={}, flowId={}", projectId, flowId);
            scheduleLoopFlow(projectId, flowId);
        }
    }
}
