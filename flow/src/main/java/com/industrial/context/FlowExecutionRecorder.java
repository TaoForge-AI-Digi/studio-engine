package com.industrial.context;

import com.industrial.model.FlowDefinition;
import com.industrial.model.FlowNode;
import lombok.Getter;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

@Getter
public class FlowExecutionRecorder {

    private final String executionId;
    private final String projectId;
    private final String flowId;
    private final String triggerType;
    private final long startTime;
    private final String recordFilePath;

    private final Queue<ExecutionRecord> records = new ConcurrentLinkedQueue<>();
    private final Map<Integer, AtomicInteger> lastRecordIndexByNode = new ConcurrentHashMap<>();

    public record ExecutionRecord(
            long timestamp,
            int nodeSeq,
            String nodeId,
            String nodeName,
            String status,
            String inputData,
            String outputData,
            long duration,
            String errorMessage,
            String port
    ) {}

    public FlowExecutionRecorder(FlowExecutionContext context, String recordDir) {
        this.executionId = context.getExecutionId();
        this.projectId = context.getProjectId();
        this.flowId = context.getFlowId();
        this.triggerType = context.getTriggerType();
        this.startTime = context.getStartTime();

        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String fileName = String.format("execution_%s_%s_%s.csv",
                flowId, sdf.format(new Date(startTime)), executionId.substring(0, 8));
        this.recordFilePath = recordDir + File.separator + fileName;
    }

    public void recordNodeStart(FlowNode node, Map<String, Object> inputs) {
        records.offer(new ExecutionRecord(
            System.currentTimeMillis(),
            node.getSeq(),
            node.getNodeId(),
            node.getName(),
            "RUNNING",
            serializeData(inputs),
            null,
            0,
            null,
            null
        ));
    }

    public void recordNodeComplete(FlowNode node, Map<String, Object> outputs, String port) {
        ExecutionRecord lastRecord = findLastRecord(node.getSeq());
        long duration = lastRecord != null ? System.currentTimeMillis() - lastRecord.timestamp() : 0;

        records.offer(new ExecutionRecord(
            System.currentTimeMillis(),
            node.getSeq(),
            node.getNodeId(),
            node.getName(),
            "COMPLETED",
            lastRecord != null ? lastRecord.inputData() : null,
            serializeData(outputs),
            duration,
            null,
            port
        ));
    }

    public void recordNodeFailed(FlowNode node, String errorMessage) {
        ExecutionRecord lastRecord = findLastRecord(node.getSeq());
        long duration = lastRecord != null ? System.currentTimeMillis() - lastRecord.timestamp() : 0;

        records.offer(new ExecutionRecord(
            System.currentTimeMillis(),
            node.getSeq(),
            node.getNodeId(),
            node.getName(),
            "FAILED",
            lastRecord != null ? lastRecord.inputData() : null,
            null,
            duration,
            errorMessage,
            null
        ));
    }

    public void recordFlowStart() {
        records.offer(new ExecutionRecord(
            startTime,
            0,
            "SYSTEM",
            "流程开始",
            "START",
            null,
            null,
            0,
            null,
            triggerType
        ));
    }

    public void recordFlowEnd(String status, Object result, String errorMessage) {
        records.offer(new ExecutionRecord(
            System.currentTimeMillis(),
            -1,
            "SYSTEM",
            "流程结束",
            status,
            null,
            serializeData(result),
            System.currentTimeMillis() - startTime,
            errorMessage,
            null
        ));
    }

    private ExecutionRecord findLastRecord(int nodeSeq) {
        int size = records.size();
        if (size == 0) {
            return null;
        }
        List<ExecutionRecord> list = new ArrayList<>(size);
        for (ExecutionRecord r : records) {
            if (r.nodeSeq() == nodeSeq) {
                list.add(r);
            }
        }
        return list.isEmpty() ? null : list.get(list.size() - 1);
    }

    private String serializeData(Object data) {
        if (data == null) {
            return "";
        }
        if (data instanceof Map) {
            try {
                return com.alibaba.fastjson2.JSON.toJSONString(data);
            } catch (Exception e) {
                return data.toString();
            }
        }
        return String.valueOf(data);
    }

    public void saveToFile() throws IOException {
        Path path = Paths.get(recordFilePath);
        Files.createDirectories(path.getParent());

        boolean fileExists = Files.exists(path);
        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(path,
                java.nio.charset.StandardCharsets.UTF_8,
                fileExists ? java.nio.file.StandardOpenOption.APPEND : java.nio.file.StandardOpenOption.CREATE))) {
            if (!fileExists) {
                writer.println("执行ID,时间戳,节点序号,节点ID,节点名称,状态,输入数据,输出数据,执行时长(ms),错误信息,输出端口");
            }
            for (ExecutionRecord record : records) {
                writer.println(formatCsvRecord(record));
            }
        }
        records.clear();
    }

    private String formatCsvRecord(ExecutionRecord record) {
        return String.format("%s,%d,%d,%s,%s,%s,%s,%s,%d,%s,%s",
                executionId,
                record.timestamp(),
                record.nodeSeq(),
                escapeCsv(record.nodeId()),
                escapeCsv(record.nodeName()),
                record.status(),
                escapeCsv(record.inputData()),
                escapeCsv(record.outputData()),
                record.duration(),
                escapeCsv(record.errorMessage()),
                escapeCsv(record.port())
        );
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public Map<String, Object> getExecutionSummary(FlowDefinition flowDefinition) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("executionId", executionId);
        summary.put("projectId", projectId);
        summary.put("flowId", flowId);
        summary.put("triggerType", triggerType);
        summary.put("startTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date(startTime)));
        summary.put("endTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date(System.currentTimeMillis())));
        summary.put("duration", System.currentTimeMillis() - startTime);

        long completedCount = records.stream().filter(r -> "COMPLETED".equals(r.status())).count();
        long failedCount = records.stream().filter(r -> "FAILED".equals(r.status())).count();

        summary.put("totalNodes", flowDefinition != null ? flowDefinition.getNodes().size() : 0);
        summary.put("completedNodes", completedCount);
        summary.put("failedNodes", failedCount);
        summary.put("recordFile", recordFilePath);

        return summary;
    }
}
