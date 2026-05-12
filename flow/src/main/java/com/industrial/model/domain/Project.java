package com.industrial.model.domain;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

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
    private String description;

    @JSONField(name = "created", format = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime created;

    @JSONField(name = "updated", format = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updated;

    @JSONField(name = "flowCount")
    private Integer flowCount;

    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.created = now;
        this.updated = now;
        this.flowCount = 0;
    }

    public void onUpdate() {
        this.updated = LocalDateTime.now();
    }
}
