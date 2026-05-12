package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

/**
 * ============================================================
 * 项目索引信息模型 (Project Index Info Model)
 * ============================================================
 *
 * 【职责说明】
 * ProjectIndexInfo 是单个项目的索引信息模型，
 * 用于 project_index.json 中存储每个项目的基本信息。
 *
 * 【字段说明】
 *
 * | 字段 | 类型 | 说明 |
 * |------|------|------|
 * | id | String | 项目唯一标识符 |
 * | name | String | 项目显示名称 |
 * | description | String | 项目描述信息 |
 * | createTime | Long | 项目创建时间戳 |
 * | updateTime | Long | 项目更新时间戳 |
 * | flowCount | Integer | 项目下的流程数量 |
 *
 * 【JSON 示例】
 *
 * ```json
 * {
 *   "id": "project_001",
 *   "name": "数据采集项目",
 *   "description": "用于采集传感器数据",
 *   "createTime": 1640000000000,
 *   "updateTime": 1640100000000,
 *   "flowCount": 5
 * }
 * ```
 *
 * 【使用场景】
 *
 * 1. 项目列表展示
 *    - 显示项目名称、描述
 *    - 显示流程数量
 *
 * 2. 项目搜索
 *    - 按名称模糊搜索
 *    - 按描述关键词搜索
 *
 * 3. 项目统计
 *    - 统计项目总数
 *    - 统计流程总数
 *
 * 【注意事项】
 *
 * - flowCount 字段用于快速统计，避免遍历项目目录
 * - createTime 和 updateTime 使用毫秒时间戳
 * - id 在整个系统中应保持唯一
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
public class ProjectIndexInfo {

    /**
     * 项目ID
     */
    @JSONField(name = "id")
    private String id;

    /**
     * 项目名称
     */
    @JSONField(name = "name")
    private String name;

    /**
     * 项目描述
     */
    @JSONField(name = "description")
    private String description;

    /**
     * 项目创建时间
     */
    @JSONField(name = "createTime")
    private Long createTime;

    /**
     * 项目更新时间
     */
    @JSONField(name = "updateTime")
    private Long updateTime;

    /**
     * 流程数量
     */
    @JSONField(name = "flowCount")
    private Integer flowCount;
}
