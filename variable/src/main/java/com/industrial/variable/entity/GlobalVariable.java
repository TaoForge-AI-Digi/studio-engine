package com.industrial.variable.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 全局变量实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalVariable implements Serializable {
    
    private static final long serialVersionUID = 1L;
    private String id;
    private String name;
    private String dataType;
    @Builder.Default
    private String defaultValue = "";
    @Builder.Default
    private String currentValue = "";
    private String description;
    @Builder.Default
    private Boolean enabled = true;
    @Builder.Default
    private Boolean editable = true;
}
