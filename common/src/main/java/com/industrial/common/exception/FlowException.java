package com.industrial.common.exception;

import com.industrial.common.BizException;
import com.industrial.common.enums.ResultCode;
import lombok.Getter;

/**
 * 流程引擎基础异常类
 * 所有流程引擎相关异常的父类
 */
@Getter
public class FlowException extends BizException {

    private static final long serialVersionUID = 1L;

    /** 流程ID */
    private final String flowId;

    /** 项目ID */
    private final String projectId;

    /** 节点序号 */
    private final Integer nodeSeq;

    /** 节点类型 */
    private final String nodeType;

    public FlowException(ResultCode resultCode) {
        super(resultCode);
        this.flowId = null;
        this.projectId = null;
        this.nodeSeq = null;
        this.nodeType = null;
    }

    public FlowException(ResultCode resultCode, String message) {
        super(resultCode, message);
        this.flowId = null;
        this.projectId = null;
        this.nodeSeq = null;
        this.nodeType = null;
    }

    public FlowException(ResultCode resultCode, String message, Throwable cause) {
        super(resultCode, message, cause);
        this.flowId = null;
        this.projectId = null;
        this.nodeSeq = null;
        this.nodeType = null;
    }

    public FlowException(int code, String message) {
        super(code, message);
        this.flowId = null;
        this.projectId = null;
        this.nodeSeq = null;
        this.nodeType = null;
    }

    protected FlowException(ResultCode resultCode, String flowId, String projectId, Integer nodeSeq, String nodeType) {
        super(resultCode, buildMessage(resultCode, flowId, projectId, nodeSeq, nodeType));
        this.flowId = flowId;
        this.projectId = projectId;
        this.nodeSeq = nodeSeq;
        this.nodeType = nodeType;
    }

    protected FlowException(ResultCode resultCode, String message, String flowId, String projectId, Integer nodeSeq, String nodeType) {
        super(resultCode, buildDetailedMessage(resultCode, message, flowId, projectId, nodeSeq, nodeType));
        this.flowId = flowId;
        this.projectId = projectId;
        this.nodeSeq = nodeSeq;
        this.nodeType = nodeType;
    }

    private static String buildMessage(ResultCode resultCode, String flowId, String projectId, Integer nodeSeq, String nodeType) {
        StringBuilder sb = new StringBuilder();
        if (flowId != null) {
            sb.append("flowId=").append(flowId);
        }
        if (projectId != null) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("projectId=").append(projectId);
        }
        if (nodeSeq != null) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("nodeSeq=").append(nodeSeq);
        }
        if (nodeType != null) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("nodeType=").append(nodeType);
        }
        if (sb.length() > 0) {
            sb.append(" - ");
        }
        sb.append(resultCode.getMessage());
        return sb.toString();
    }

    private static String buildDetailedMessage(ResultCode resultCode, String customMessage, String flowId, String projectId, Integer nodeSeq, String nodeType) {
        StringBuilder sb = new StringBuilder();
        if (flowId != null) {
            sb.append("flowId=").append(flowId);
        }
        if (projectId != null) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("projectId=").append(projectId);
        }
        if (nodeSeq != null) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("nodeSeq=").append(nodeSeq);
        }
        if (nodeType != null) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("nodeType=").append(nodeType);
        }
        if (sb.length() > 0) {
            sb.append(" - ");
        }
        sb.append(customMessage).append(" (").append(resultCode.getMessage()).append(")");
        return sb.toString();
    }

    // ==================== 静态工厂方法 ====================

    public static FlowException notFound(String flowId) {
        return new FlowException(ResultCode.FLOW_NOT_FOUND, flowId, null, null, null);
    }

    public static FlowException notFound(String flowId, String projectId) {
        return new FlowException(ResultCode.FLOW_NOT_FOUND, flowId, projectId, null, null);
    }

    public static FlowException executionFailed(String flowId, String projectId) {
        return new FlowException(ResultCode.FLOW_EXECUTION_FAILED, flowId, projectId, null, null);
    }

    public static FlowException executionFailed(String flowId, String projectId, Integer nodeSeq) {
        return new FlowException(ResultCode.FLOW_NODE_EXECUTION_FAILED, flowId, projectId, nodeSeq, null);
    }

    public static FlowException executionFailed(String message, Throwable cause) {
        return new FlowException(ResultCode.FLOW_EXECUTION_FAILED, message, cause);
    }

    public static FlowException noNodes(String flowId, String projectId) {
        return new FlowException(ResultCode.FLOW_NO_NODES, flowId, projectId, null, null);
    }

    public static FlowException nodeNotRegistered(String nodeType) {
        return new FlowException(ResultCode.FLOW_NODE_NOT_REGISTERED, null, null, null, nodeType);
    }

    public static FlowException nodeNotRegistered(String nodeType, String flowId, Integer nodeSeq) {
        return new FlowException(ResultCode.FLOW_NODE_NOT_REGISTERED, flowId, null, nodeSeq, nodeType);
    }

    public static FlowException loopNotAllowed(String flowId) {
        return new FlowException(ResultCode.FLOW_LOOP_NOT_ALLOWED, flowId, null, null, null);
    }

    public static FlowException loopNotAllowed(String flowId, String detail) {
        return new FlowException(ResultCode.FLOW_LOOP_NOT_ALLOWED, 
                flowId + " - " + detail, flowId, null, null, null);
    }

    public static FlowException circularCall(String targetFlowId, java.util.List<String> callChain) {
        String chainStr = callChain != null ? String.join(" → ", callChain) : "";
        String message = "检测到循环调用: " + chainStr + " → " + targetFlowId;
        return new FlowException(ResultCode.FLOW_CIRCULAR_CALL_DETECTED, message);
    }

    public static FlowException executionTimeout(String flowId, String projectId) {
        return new FlowException(ResultCode.FLOW_EXECUTION_TIMEOUT, flowId, projectId, null, null);
    }

    public static FlowException executionCancelled(String flowId, String projectId) {
        return new FlowException(ResultCode.FLOW_EXECUTION_CANCELLED, flowId, projectId, null, null);
    }

    public static FlowException alreadyExists(String flowId) {
        return new FlowException(ResultCode.FLOW_ALREADY_EXISTS, flowId, null, null, null);
    }

    public static FlowException createFailed(String message) {
        return new FlowException(ResultCode.FLOW_CREATE_FAILED, message);
    }

    public static FlowException deleteFailed(String message) {
        return new FlowException(ResultCode.FLOW_DELETE_FAILED, message);
    }

    public static FlowException recordSaveFailed(String message, Throwable cause) {
        return new FlowException(ResultCode.RECORD_SAVE_FAILED, message, cause);
    }

    public static FlowException recordReadFailed(String message, Throwable cause) {
        return new FlowException(ResultCode.RECORD_READ_FAILED, message, cause);
    }
}
