package com.industrial.exception;

import com.industrial.common.enums.ResultCode;
import com.industrial.common.exception.FlowException;

/**
 * ============================================================
 * 节点未注册异常 (Node Not Registered Exception)
 * ============================================================
 *
 * 【职责说明】
 * NodeNotRegisteredException 是节点未注册异常，
 * 当流程执行时发现节点类型未注册到节点注册器时抛出。
 *
 * 【异常场景】
 *
 * 1. 节点类型未知
 *    - 流程定义中的节点类型在注册器中不存在
 *    - 可能由于版本不匹配或配置错误
 *
 * 2. 节点未正确注册
 *    - 节点实现类未添加 @Component 注解
 *    - 节点实现类未使用 @NodeType 注解
 *    - Spring 组件扫描未包含该包
 *
 * 【错误码】
 *
 * 使用统一错误码: FLOW_NODE_NOT_REGISTERED
 *
 * 【异常构造方式】
 *
 * | 方法 | 使用场景 |
 * |------|----------|
 * | of(nodeType) | 未知节点类型 |
 * | of(nodeType, flowId, nodeSeq) | 已知节点位置 |
 *
 * 【使用示例】
 *
 * ```java
 * // 简单场景
 * throw NodeNotRegisteredException.of("unknown_node");
 *
 * // 详细场景
 * throw NodeNotRegisteredException.of("unknown_node", "flow_001", 3);
 * ```
 *
 * 【异常信息格式】
 *
 * 简单格式: "节点类型未注册: {nodeType}"
 *
 * 详细格式: "flowId={flowId}, nodeSeq={nodeSeq} - 节点类型未注册: {nodeType}"
 *
 * @author Industrial Team
 * @version 1.0
 */
public class NodeNotRegisteredException extends FlowException {

    private static final long serialVersionUID = 1L;

    public NodeNotRegisteredException(String nodeType) {
        super(ResultCode.FLOW_NODE_NOT_REGISTERED, 
              "节点类型未注册: " + nodeType,
              null, null, null, nodeType);
    }

    public NodeNotRegisteredException(String nodeType, String flowId, Integer nodeSeq) {
        super(ResultCode.FLOW_NODE_NOT_REGISTERED, 
              "flowId=" + flowId + ", nodeSeq=" + nodeSeq + " - 节点类型未注册: " + nodeType,
              flowId, null, nodeSeq, nodeType);
    }

    // 静态工厂方法
    public static NodeNotRegisteredException of(String nodeType) {
        return new NodeNotRegisteredException(nodeType);
    }

    public static NodeNotRegisteredException of(String nodeType, String flowId, Integer nodeSeq) {
        return new NodeNotRegisteredException(nodeType, flowId, nodeSeq);
    }
}
