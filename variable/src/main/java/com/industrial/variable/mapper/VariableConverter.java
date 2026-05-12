package com.industrial.variable.mapper;

import com.industrial.variable.dto.VariableDTO;
import com.industrial.variable.entity.GlobalVariable;
import org.springframework.stereotype.Component;

/**
 * GlobalVariable实体与DTO转换器
 */
@Component
public class VariableConverter {
    
    public VariableDTO toDTO(GlobalVariable entity) {
        if (entity == null) {
            return null;
        }
        
        return VariableDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .dataType(entity.getDataType())
                .defaultValue(entity.getDefaultValue())
                .currentValue(entity.getCurrentValue())
                .description(entity.getDescription())
                .enabled(entity.getEnabled())
                .editable(entity.getEditable())
                .valueSource("global")
                .build();
    }
    
    public GlobalVariable toEntity(VariableDTO dto) {
        if (dto == null) {
            return null;
        }
        
        return GlobalVariable.builder()
                .name(dto.getName())
                .dataType(dto.getDataType())
                .defaultValue(dto.getDefaultValue())
                .currentValue(dto.getCurrentValue())
                .description(dto.getDescription())
                .enabled(dto.getEnabled() != null ? dto.getEnabled() : true)
                .editable(dto.getEditable() != null ? dto.getEditable() : true)
                .build();
    }
}
