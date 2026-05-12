package com.industrial.model;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.util.Map;

/**
 * ============================================================
 * 项目索引模型 (Project Index Model)
 * ============================================================
 *
 * 【职责说明】
 * ProjectIndex 是项目索引的数据模型，
 * 用于存储和管理所有项目的索引信息。
 *
 * 【数据结构】
 *
 * 索引结构为 Map 形式，key 为项目ID，value 为项目索引信息：
 *
 * ```json
 * {
 *   "projects": {
 *     "project001": {
 *       "id": "project001",
 *       "name": "项目A",
 *       "flowCount": 5
 *     },
 *     "project002": {
 *       "id": "project002",
 *       "name": "项目B",
 *       "flowCount": 3
 *     }
 *   }
 * }
 * ```
 *
 * 【文件位置】
 *
 * 存储路径: data/projects/project_index.json
 *
 * 【使用场景】
 *
 * 1. 项目列表查询
 *    - 获取所有项目的基本信息
 *    - 显示项目数量统计
 *
 * 2. 项目快速定位
 *    - 根据项目ID快速查找项目信息
 *    - 判断项目是否存在
 *
 * 3. 索引同步
 *    - 项目创建时添加到索引
 *    - 项目删除时从索引移除
 *
 * 【与 ProjectIndexInfo 的关系】
 *
 * - ProjectIndex 是容器，包含多个 ProjectIndexInfo
 * - ProjectIndexInfo 是单个项目的索引信息
 * - 关系类似：List vs Element
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
public class ProjectIndex {

    /**
     * 项目索引信息Map
     * key: projectId, value: ProjectIndexInfo
     */
    @JSONField(name = "projects")
    private Map<String, ProjectIndexInfo> projects;
}
