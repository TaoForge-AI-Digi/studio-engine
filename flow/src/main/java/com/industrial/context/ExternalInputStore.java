package com.industrial.context;

import lombok.Getter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ============================================================
 * 外部输入变量存储 (External Input Store)
 * ============================================================
 *
 * 【职责说明】
 * ExternalInputStore 是流程执行上下文的外部输入参数存储组件，
 * 负责管理流程执行时的外部传入参数。
 *
 * 【功能特点】
 *
 * 1. 简单存储
 *    - 存储流程执行时的外部输入参数
 *    - 支持任意类型的值存储
 *    - 支持 null 值
 *
 * 2. 便捷操作
 *    - 提供 get/set 方法进行单个值操作
 *    - 提供 putAll 方法批量导入
 *    - 提供 contains 方法检查是否存在
 *
 * 3. 线程安全
 *    - 使用 ConcurrentHashMap 保证线程安全
 *    - 适合在多线程流程执行中使用
 *
 * 【使用场景】
 *
 * 1. 流程启动参数
 *    - 手动触发时传入的参数
 *    - API 调用时传入的参数
 *    - 定时触发时传入的参数
 *
 * 2. 子流程调用参数
 *    - CallFlowNodeExecutor 调用子流程时传入的输入参数
 *    - TriggerFlowNodeExecutor 触发流程时传入的参数
 *
 * 3. 外部系统集成
 *    - Webhook 触发时传入的 Webhook 数据
 *    - 设备事件触发时传入的设备数据
 *
 * 【数据流】
 *
 * 外部系统 ──► ExternalInputStore ──► 流程执行上下文
 *                     │
 *                     ▼
 *              resolveConfig() ──► 节点配置
 *
 * @author Industrial Team
 * @version 1.0
 */
@Getter
public class ExternalInputStore {

    /**
     * 输入参数存储表
     *
     * key: 参数名称
     * value: 参数值（任意类型）
     */
    private final Map<String, Object> inputs = new ConcurrentHashMap<>();

    /**
     * 设置单个输入参数
     *
     * @param name 参数名称
     * @param value 参数值
     */
    public void set(String name, Object value) {
        inputs.put(name, value);
    }

    /**
     * 获取输入参数
     *
     * @param name 参数名称
     * @return 参数值，如果不存在返回 null
     */
    public Object get(String name) {
        return inputs.get(name);
    }

    /**
     * 获取输入参数，如果不存在返回默认值
     *
     * @param name 参数名称
     * @param defaultValue 默认值
     * @return 参数值或默认值
     */
    public Object getOrDefault(String name, Object defaultValue) {
        return inputs.getOrDefault(name, defaultValue);
    }

    /**
     * 批量设置输入参数
     *
     * 将 Map 中的所有参数添加到存储中。
     * 如果参数已存在，会覆盖原有值。
     *
     * @param inputMap 参数映射表
     */
    public void putAll(Map<String, Object> inputMap) {
        if (inputMap != null) {
            inputs.putAll(inputMap);
        }
    }

    /**
     * 获取所有输入参数的副本
     *
     * 返回一个不可变的 Map 副本，防止外部修改。
     *
     * @return 输入参数的副本
     */
    public Map<String, Object> getAll() {
        return Map.copyOf(inputs);
    }

    /**
     * 检查参数是否存在
     *
     * @param name 参数名称
     * @return true 如果参数存在
     */
    public boolean contains(String name) {
        return inputs.containsKey(name);
    }

    /**
     * 清空所有输入参数
     *
     * 通常在测试或重置时使用。
     */
    public void clear() {
        inputs.clear();
    }
}
