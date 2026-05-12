package com.industrial.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * ============================================================
 * 节点类型注解 (Node Type Annotation)
 * ============================================================
 *
 * 【功能说明】
 * @NodeType 用于标识流程节点的类型，是节点注册的核心注解。
 *
 * 【使用位置】
 * - 只能标注在类上 (ElementType.TYPE)
 * - 保留到运行时 (RetentionPolicy.RUNTIME)
 *
 * 【核心作用】
 *
 * 1. 节点注册
 *    - 节点注册器扫描所有带有此注解的类
 *    - 将注解值作为节点类型的唯一标识
 *    - 建立类型与执行器的映射关系
 *
 * 2. 节点查找
 *    - 根据流程定义中的节点类型字符串
 *    - 查找对应的节点执行器
 *    - 执行节点逻辑
 *
 * 3. 流程解析
 *    - 流程反序列化时识别节点类型
 *    - 验证节点类型是否已注册
 *
 * 【使用示例】
 *
 * ```java
 * @Slf4j
 * @Component
 * @NodeType("modbus_tcp_read")  // 定义节点类型
 * @NodeName("Modbus读取")
 * @NodeCategory(tag = "device_nodes", name = "设备操作")
 * public class ModbusTcpRead implements FlowNodeExecutor {
 *     // 实现节点执行逻辑
 * }
 * ```
 *
 * 【注解属性】
 *
 * | 属性 | 类型 | 说明 |
 * |------|------|------|
 * | value | String | 节点类型的唯一标识字符串 |
 *
 * 【节点类型值定义】
 *
 * 参见 FlowConstants.NODE_TYPE_* 系列常量：
 * - "start" - 开始节点
 * - "end" - 结束节点
 * - "condition" - 条件分支
 * - "delay" - 延时节点
 * - "modbus_tcp_read" - Modbus读取
 * - "tcp_read" - TCP读取
 * - 等等...
 *
 * 【注意事项】
 *
 * - 节点类型值必须唯一
 * - 通常与 FlowConstants 中的常量保持一致
 * - 区分大小写
 *
 * @author Industrial Team
 * @version 1.0
 * @see com.industrial.constant.FlowConstants
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface NodeType {

    /**
     * 节点类型（唯一标识）
     * 用于节点注册、查找和序列化
     */
    String value();
}
