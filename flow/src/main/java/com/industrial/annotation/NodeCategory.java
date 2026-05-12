package com.industrial.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * ============================================================
 * 节点分组注解 (Node Category Annotation)
 * ============================================================
 *
 * 【功能说明】
 * @NodeCategory 用于标识流程节点的分组类别，用于前端节点分类展示。
 *
 * 【使用位置】
 * - 只能标注在类上 (ElementType.TYPE)
 * - 保留到运行时 (RetentionPolicy.RUNTIME)
 *
 * 【核心作用】
 *
 * 1. 节点分类
 *    - 将节点按功能分组
 *    - 前端拖拽面板按组展示
 *    - 便于用户查找和使用
 *
 * 2. 分组管理
 *    - 通用节点：start, end, delay, calculate
 *    - 设备操作：modbus, tcp, ttl 等
 *    - 流程控制：call_flow, trigger_flow
 *
 * 【使用示例】
 *
 * ```java
 * @Component
 * @NodeType("modbus_tcp_read")
 * @NodeName("Modbus读取")
 * @NodeCategory(
 *     tag = "device_nodes",      // 分组标识
 *     name = "设备操作",          // 分组显示名称
 *     icon = "device-icon",      // 分组图标
 *     description = "设备通信相关节点"  // 分组描述
 * )
 * public class ModbusTcpRead implements FlowNodeExecutor {
 *     // 实现节点执行逻辑
 * }
 * ```
 *
 * 【注解属性】
 *
 * | 属性 | 类型 | 默认值 | 说明 |
 * |------|------|--------|------|
 * | tag | String | - | 分组标签，唯一标识 |
 * | name | String | - | 分组显示名称 |
 * | icon | String | "" | 分组图标 |
 * | description | String | "" | 分组描述 |
 *
 * 【预定义分组】
 *
 * | 标签(tag) | 显示名称(name) | 包含节点 |
 * |-----------|----------------|----------|
 * | common | 通用 | start, end, delay, calculate, variables_update |
 * | device_nodes | 设备操作 | modbus_*, tcp_*, ttl_* |
 * | flow_control | 流程控制 | call_flow, trigger_flow |
 * | custom | 自定义 | 用户自定义节点 |
 *
 * 【注意事项】
 *
 * - tag 值应唯一
 * - 建议使用英文标签便于代码管理
 * - name 使用中文便于用户理解
 *
 * @author Industrial Team
 * @version 1.0
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface NodeCategory {

    /**
     * 分组标签（唯一标识）
     * 用于接口返回时的key
     */
    String tag();

    /**
     * 分组名称（中文显示名称）
     */
    String name();

    /**
     * 分组图标
     */
    String icon() default "";

    /**
     * 分组描述
     */
    String description() default "";
}
