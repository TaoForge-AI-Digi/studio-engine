package com.industrial.ui.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 页面实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Page {
    private String id;
    private String name;
    private String description;
    private String background;
    private List<Map<String, Object>> components;
    private boolean scalable;
    private boolean showGrid;
    private boolean snapToGrid;
    private Integer height;
    private Integer gridSize;
    private BigDecimal scale;
    private Integer width;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public void onCreate() {
        createTime = LocalDateTime.now();
        updateTime = LocalDateTime.now();
    }

    public void onUpdate() {
        updateTime = LocalDateTime.now();
    }
}
