package com.industrial.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * ============================================================
 * 最大输出变量数注解 (Max Output Variables Annotation)
 * ============================================================
 *
 * 【功能说明】
 * @MaxOutputVariables 用于标识流程节点支持的最大输出变量数量。
 *
 * 【使用位置】
 * - 只能标注在类上 (ElementType.TYPE)
 * - 保留到运行时 (RetentionPolicy.RUNTIME)
 *
 * 【核心作用】
 *
 * 1. 限制输出
 *    - 限制节点可配置的输出变量数量
 *    - 前端根据此值限制用户添加输出
 *
 * 2. 动态输出
 *    - 支持动态输出变量的节点使用此注解
 *    - 例如设备节点，输出变量由设备定义决定
 *
 * 3. 静态输出
 *    - 输出变量固定的节点可省略此注解
 *    - 默认值为 0，表示不支持输出变量
 *
 * 【使用示例】
 *
 * ```java
 * // 最多支持1个输出变量
 * @MaxOutputVariables(1)
 * public class CalculateNodeExecutor implements FlowNodeExecutor {
 *     // 计算节点只输出一个结果
 * }
 *
 * // 最多支持2个输出变量
 * @MaxOutputVariables(2)
 * public class ModbusTcpRead implements FlowNodeExecutor {
 *     // Modbus读取节点可能输出多个值
 * }
 *
 * // 不支持输出变量（默认值）
 * public class StartNodeExecutor implements FlowNodeExecutor {
 *     // 开始节点不需要输出变量
 * }
 * ```
 *
 * 【注解属性】
 *
 * | 属性 | 类型 | 默认值 | 说明 |
 * |------|------|--------|------|
 * | value | int | 0 | 最大输出变量数量 |
 *
 * 【使用场景】
 *
 * | 节点类型 | MaxOutputVariables值 | 说明 |
 * |----------|---------------------|------|
 * | StartNodeExecutor | 0 (默认) | 开始节点无输出 |
 * | CalculateNodeExecutor | 1 | 计算节点输出一个结果 |
 * | ModbusTcpRead | 2 | 设备节点可能多输出 |
 * | VariablesUpdateNodeExecutor | 0 | 变量修改节点无输出 |
 * | IfNodeExecutor | 0 | 条件节点无输出 |
 *
 * 【注意事项】
 *
 * - 默认值 0 表示不支持输出变量
 * - 值为 -1 表示不限制输出数量
 * - 前端应根据此值限制配置界面
 *
 * @author Industrial Team
 * @version 1.0
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxOutputVariables {

    /**
     * 最大输出变量数
     * 默认为0，表示不支持输出变量
     *
     * @return 最大输出变量数量
     */
    int value() default 0;
}
