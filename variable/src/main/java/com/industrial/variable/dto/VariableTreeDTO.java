package com.industrial.variable.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 变量树DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariableTreeDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Object globalVariables;
    private Object deviceVariables;
    private Object nodeOutputVariables;
}
