package com.industrial.ui.entity;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * UI组件配置
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UiComponentConfig implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private String componentId;
    private String componentName;
    private String componentType;
    @Builder.Default
    private String triggerEvent = "click";
    private String pageId;
    private String pageName;
    @Builder.Default
    private Boolean enabled = true;
}
