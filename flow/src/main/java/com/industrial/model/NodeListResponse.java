package com.industrial.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * ============================================================
 * 节点列表响应DTO (Node List Response DTO)
 * ============================================================
 *
 * 【职责说明】
 * NodeListResponse 是节点列表的响应数据模型，
 * 返回按分组分类的所有可用节点信息。
 *
 * 【数据结构】
 *
 * ```json
 * {
 *   "version": "1.0",
 *   "categories": {
 *     "common": {
 *       "name": "通用",
 *       "icon": "common-icon"
 *     },
 *     "device_nodes": {
 *       "name": "设备操作",
 *       "icon": "device-icon"
 *     }
 *   },
 *   "nodes": {
 *     "common": [
 *       {"tag": "common", "name": "开始"},
 *       {"tag": "common", "name": "结束"},
 *       {"tag": "common", "name": "延时"}
 *     ],
 *     "device_nodes": [
 *       {"tag": "device_nodes", "name": "Modbus读取"},
 *       {"tag": "device_nodes", "name": "TCP写入"}
 *     ]
 *   }
 * }
 * ```
 *
 * 【内部类说明】
 *
 * 1. CategoryInfo - 分组基本信息
 *    - name: 分组显示名称
 *    - icon: 分组图标
 *
 * 2. NodeDetailInfo - 节点详细信息
 *    - tag: 所属分组标签
 *    - name: 节点显示名称
 *
 * 【使用场景】
 *
 * 1. 流程设计器
 *    - 左侧节点拖拽面板
 *    - 按分组展示可用节点
 *
 * 2. 节点管理
 *    - 查看所有可用节点
 *    - 统计节点数量
 *
 * 3. 前端渲染
 *    - categories 用于渲染分组列表
 *    - nodes 用于渲染节点卡片
 *
 * 【分组定义】
 *
 * | 分组标签 | 分组名称 | 说明 |
 * |----------|----------|------|
 * | common | 通用 | start, end, delay, calculate |
 * | device_nodes | 设备操作 | modbus, tcp, ttl 等 |
 * | flow_control | 流程控制 | call_flow, trigger_flow |
 *
 * @author Industrial Team
 * @version 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NodeListResponse {

    private String version;

    /**
     * 分组信息
     * key: tag (分组标签), value: 分组基本信息
     */
    private Map<String, CategoryInfo> categories;

    /**
     * 分组详情
     * key: tag (分组标签), value: 该分组下的节点列表
     */
    private Map<String, List<NodeDetailInfo>> nodes;

    /**
     * 分组基本信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryInfo {
        private String name;
        private String icon;
    }

    /**
     * 节点详细信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NodeDetailInfo {
        private String tag;
        private String name;
    }
}
