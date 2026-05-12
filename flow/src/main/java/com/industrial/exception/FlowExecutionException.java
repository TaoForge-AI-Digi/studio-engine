package com.industrial.exception;

import com.industrial.common.exception.FlowException;

/**
 * ============================================================
 * 流程执行异常 (Flow Execution Exception)
 * ============================================================
 *
 * 【职责说明】
 * FlowExecutionException 是流程执行异常，
 * 当流程执行过程中发生错误时抛出。
 *
 * 【异常分类】
 *
 * 1. 流程级异常
 *    - 流程开始执行前发现的问题
 *    - 流程执行超时
 *    - 流程被取消
 *
 * 2. 节点级异常
 *    - 节点配置错误
 *    - 节点执行失败
 *    - 设备通信错误
 *
 * 【异常构造方式】
 *
 * | 构造方法 | 使用场景 |
 * |----------|----------|
 * | (message) | 简单错误消息 |
 * | (message, flowId, projectId) | 带流程信息 |
 * | (message, flowId, projectId, nodeSeq) | 带节点信息 |
 * | (message, cause) | 带根因异常 |
 * | (message, cause, flowId, projectId, nodeSeq) | 全量信息 |
 *
 * 【错误码】
 *
 * | 场景 | 错误码 |
 * |------|--------|
 * | 流程执行失败 | FLOW_EXECUTION_FAILED |
 * | 节点执行失败 | FLOW_NODE_EXECUTION_FAILED |
 *
 * 【使用示例】
 *
 * ```java
 * // 流程级异常
 * throw new FlowExecutionException("流程执行超时");
 *
 * // 带上下文信息
 * throw new FlowExecutionException(
 *     "设备连接失败",
 *     "flow_001",
 *     "project_001"
 * );
 *
 * // 节点级异常
 * throw new FlowExecutionException(
 *     "Modbus读取失败",
 *     "flow_001",
 *     "project_001",
 *     3  // nodeSeq
 * );
 *
 * // 带根因
 * throw new FlowExecutionException(
 *     "读取失败",
 *     new IOException("连接被拒绝")
 * );
 * ```
 *
 * 【异常信息格式】
 *
 * 流程级: "flowId={flowId}, projectId={projectId} - {message}"
 *
 * 节点级: "flowId={flowId}, projectId={projectId}, nodeSeq={nodeSeq} - {message}"
 *
 * @author Industrial Team
 * @version 1.0
 */
public class FlowExecutionException extends FlowException {

    private static final long serialVersionUID = 1L;

    public FlowExecutionException(String message) {
        super(com.industrial.common.enums.ResultCode.FLOW_EXECUTION_FAILED, message);
    }

    public FlowExecutionException(String message, String flowId, String projectId) {
        super(com.industrial.common.enums.ResultCode.FLOW_EXECUTION_FAILED, 
              "flowId=" + flowId + ", projectId=" + projectId + " - " + message,
              flowId, projectId, null, null);
    }

    public FlowExecutionException(String message, String flowId, String projectId, Integer nodeSeq) {
        super(com.industrial.common.enums.ResultCode.FLOW_NODE_EXECUTION_FAILED, 
              "flowId=" + flowId + ", projectId=" + projectId + ", nodeSeq=" + nodeSeq + " - " + message,
              flowId, projectId, nodeSeq, null);
    }

    public FlowExecutionException(String message, Throwable cause) {
        super(com.industrial.common.enums.ResultCode.FLOW_EXECUTION_FAILED, message, cause);
    }

    public FlowExecutionException(String message, Throwable cause, String flowId, String projectId, Integer nodeSeq) {
        super(com.industrial.common.enums.ResultCode.FLOW_NODE_EXECUTION_FAILED, 
              "flowId=" + flowId + ", projectId=" + projectId + ", nodeSeq=" + nodeSeq + " - " + message,
              flowId, projectId, nodeSeq, null);
    }
}
