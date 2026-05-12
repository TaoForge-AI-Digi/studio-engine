package com.industrial.variable.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalVariableDTO {
    
    private String name;
    private String dataType;
    private String defaultValue;
    private String currentValue;
    private String description;
    private String unit;
    private Boolean enabled;
    private Boolean editable;
}
