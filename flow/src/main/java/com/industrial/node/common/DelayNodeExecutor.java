package com.industrial.node.common;

import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.constant.FlowConstants;
import com.industrial.constant.FlowErrorMessages;
import com.industrial.context.FlowExecutionContext;
import com.industrial.model.FlowNode;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.util.TypeConvertUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.*;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_DELAY)
@NodeName("延迟节点")
@NodeCategory(tag = "common", name = "通用", icon = "")
public class DelayNodeExecutor implements FlowNodeExecutor {

    private static final Map<String, Long> UNIT_TO_MILLIS = Map.of(
            "ms", 1L,
            "s", 1000L,
            "m", 60_000L,
            "h", 3_600_000L
    );

    private static final ScheduledExecutorService DELAY_EXECUTOR;

    static {
        DELAY_EXECUTOR = new ScheduledThreadPoolExecutor(
            2,
            r -> {
                Thread t = new Thread(r);
                t.setName("delay-executor-" + t.getId());
                t.setDaemon(true);
                return t;
            }
        );
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("关闭延迟执行器...");
            DELAY_EXECUTOR.shutdown();
            try {
                if (!DELAY_EXECUTOR.awaitTermination(5, TimeUnit.SECONDS)) {
                    DELAY_EXECUTOR.shutdownNow();
                }
            } catch (InterruptedException e) {
                DELAY_EXECUTOR.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }, "delay-executor-shutdown-hook"));
    }

    @Override
    public void validateConfig(Map<String, Object> config) {
        if (config == null) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_NULL);
        }
        Object duration = config.get("duration");
        if (duration == null) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_MISSING_DURATION);
        }
        long durationValue = TypeConvertUtil.toLong(duration, -1);
        if (durationValue < 0) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_NEGATIVE_DURATION);
        }
        Object unit = config.get("unit");
        if (unit == null) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_MISSING_UNIT);
        }
        String unitValue = TypeConvertUtil.toString(unit, "");
        if (!UNIT_TO_MILLIS.containsKey(unitValue)) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_INVALID_UNIT);
        }
    }

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        FlowNode currentNode = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (currentNode == null || currentNode.getConfig() == null) {
            return;
        }

        Map<String, Object> resolvedConfig = context.resolveConfig(currentNode.getConfig());
        long duration = TypeConvertUtil.toLong(resolvedConfig.get("duration"), 0);
        String unit = TypeConvertUtil.toString(resolvedConfig.get("unit"), "ms");
        long multiplier = UNIT_TO_MILLIS.getOrDefault(unit, 1L);
        long delayTime = duration * multiplier;

        if (delayTime > 0) {
            log.debug("延迟执行: {} {} ({}ms)", duration, unit, delayTime);
            CountDownLatch latch = new CountDownLatch(1);

            DELAY_EXECUTOR.schedule(() -> {
                latch.countDown();
            }, delayTime, TimeUnit.MILLISECONDS);

            boolean completed = latch.await(delayTime + 1000, TimeUnit.MILLISECONDS);
            if (!completed) {
                log.warn("延迟等待超时，可能被中断: {} {}", duration, unit);
            }
        }
    }
}
