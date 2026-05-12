package com.industrial.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * ============================================================
 * 节点名称注解 (Node Name Annotation)
 * ============================================================
 *
 * 【功能说明】
 * @NodeName 用于标识流程节点的显示名称，供前端展示使用。
 *
 * 【使用位置】
 * - 只能标注在类上 (ElementType.TYPE)
 * - 保留到运行时 (RetentionPolicy.RUNTIME)
 *
 * 【核心作用】
 *
 * 1. 前端展示
 *    - 节点拖拽时的显示名称
 *    - 节点配置面板的标题
 *    - 流程设计器的节点标签
 *
 * 2. 国际化支持
 *    - 可以与国际化资源文件配合使用
 *    - 支持多语言切换
 *
 * 【使用示例】
 *
 * ```java
 * @Component
 * @NodeType("modbus_tcp_read")
 * @NodeName("Modbus读取")  // 中文显示名称
 * public class ModbusTcpRead implements FlowNodeExecutor {
 *     // 实现节点执行逻辑
 * }
 * ```
 *
 * 【注解属性】
 *
 * | 属性 | 类型 | 说明 |
 * |------|------|------|
 * | value | String | 节点的中文显示名称 |
 *
 * 【命名规范】
 *
 * - 使用简洁明了的中文名称
 * - 长度适中，建议 2-8 个字符
 * - 名称应准确反映节点功能
 *
 * 【示例命名】
 *
 * | 节点类型 | 节点名称 |
 * |----------|----------|
 * | start | 开始 |
 * | end | 结束 |
 * | condition | 条件分支 |
 * | delay | 延时 |
 * | modbus_tcp_read | Modbus读取 |
 * | tcp_write | TCP写入 |
 *
 * @author Industrial Team
 * @version 1.0
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface NodeName {

    /**
     * 节点名称（中文显示名称）
     */
    String value();
}
