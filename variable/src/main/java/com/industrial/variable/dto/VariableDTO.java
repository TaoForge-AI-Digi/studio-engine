package com.industrial.variable.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 全局变量DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariableDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    private String id;
    
    @NotBlank(message = "变量名称不能为空")
    private String name;
    
    private String dataType;
    private String defaultValue;
    private String currentValue;
    private String description;
    private Boolean enabled;
    private Boolean editable;
    private String valueSource;
    private String deviceId;
    private String nodeId;
}
