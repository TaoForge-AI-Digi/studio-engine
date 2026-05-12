package com.industrial.ui.entity;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 项目实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Project implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String name;
    @Builder.Default
    private String version = "1.0.0";
    private String description;
    private String author;
    private List<String> tags;
    private Dependencies dependencies;
    private Settings settings;

    @JSONField(name = "created", format = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime created;

    @JSONField(name = "updated", format = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updated;

    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.created = now;
        this.updated = now;
    }

    public void onUpdate() {
        this.updated = LocalDateTime.now();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Dependencies implements Serializable {
        private List<String> devices;
        private List<String> flows;
        private List<String> globals;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Settings implements Serializable {
        private List<String> autoStartFlows;
        private String logLevel;
    }
}
