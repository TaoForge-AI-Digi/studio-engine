package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * ============================================================
 * 流程索引信息模型 (Flow Index Info Model)
 * ============================================================
 *
 * 【职责说明】
 * FlowIndexInfo 是流程索引信息的数据模型，
 * 用于存储流程的摘要信息，便于快速查询和展示。
 *
 * 【字段说明】
 *
 * | 字段 | 类型 | 说明 |
 * |------|------|------|
 * | id | String | 流程唯一标识符 |
 * | name | String | 流程显示名称 |
 * | desc | String | 流程描述 |
 * | loop | boolean | 是否为循环流程 |
 * | createTime | Long | 流程创建时间戳 |
 * | updateTime | Long | 流程更新时间戳 |
 * | version | String | 流程版本号 |
 * | enabled | boolean | 是否启用 |
 *
 * 【JSON 示例】
 *
 * ```json
 * {
 *   "id": "flow_001",
 *   "name": "温度采集流程",
 *   "desc": "定时采集温度传感器数据",
 *   "loop": true,
 *   "createTime": 1640000000000,
 *   "updateTime": 1640100000000,
 *   "version": "1.0",
 *   "enabled": true
 * }
 * ```
 *
 * 【使用场景】
 *
 * 1. 流程列表展示
 *    - 显示流程名称、描述
 *    - 标识循环流程
 *
 * 2. 流程搜索
 *    - 按名称搜索
 *    - 按描述关键词搜索
 *
 * 3. 流程管理
 *    - 启用/禁用流程
 *    - 查看版本信息
 *
 * 【循环流程说明】
 *
 * loop = true 表示该流程为循环执行流程：
 * - 由 FlowScheduler 自动循环触发
 * - 不支持通过 API 直接调用
 * - 需要配置循环间隔和触发条件
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
public class FlowIndexInfo {

    /**
     * 流程ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 流程名称
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 流程描述
     */
    @JSONField(name = "desc")
    private String desc;

    /**
     * 是否为循环流程
     */
    @JSONField(name = "loop")
    private boolean loop;

    /**
     * 流程创建时间
     */
    @JSONField(name = "createTime")
    private Long createTime;

    /**
     * 流程更新时间
     */
    @JSONField(name = "updateTime")
    private Long updateTime;

    /**
     * 流程版本
     */
    @JSONField(name = "version")
    private String version;

    /**
     * 是否启用
     */
    @JSONField(name = "enabled")
    private boolean enabled = true;
}
