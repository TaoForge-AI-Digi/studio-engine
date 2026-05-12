package com.industrial.model.domain;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 项目索引VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectIndexVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @JSONField(name = "projects")
    private List<ProjectSummary> projects;

    @JSONField(name = "total")
    private Integer total;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectSummary implements Serializable {
        private String id;
        private String name;
        private String description;
        private Integer flowCount;

        @JSONField(name = "updated", format = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updated;
    }
}
