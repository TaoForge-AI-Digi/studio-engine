package com.industrial.variable.service;

import com.industrial.common.BizException;
import com.industrial.common.PageRequest;
import com.industrial.common.PageResult;
import com.industrial.variable.dto.VariableDTO;
import com.industrial.variable.dto.VariableTreeDTO;
import com.industrial.variable.entity.GlobalVariable;
import com.industrial.variable.mapper.VariableConverter;
import com.industrial.variable.repository.GlobalVariableRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 全局变量服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VariableService {

    private final GlobalVariableRepository variableRepository;
    private final VariableConverter variableConverter;

    @Transactional(readOnly = true)
    public List<VariableDTO> getAllVariables(String projectId) {
        List<GlobalVariable> all = variableRepository.findAll(projectId);
        return all.stream()
                .map(variableConverter::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<VariableDTO> getEnabledVariables(String projectId) {
        return variableRepository.findByEnabled(projectId, true).stream()
                .map(variableConverter::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<VariableDTO> getVariablesByType(String projectId, String dataType) {
        return variableRepository.findByDataType(projectId, dataType).stream()
                .map(variableConverter::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public VariableDTO getVariable(String projectId, String name) {
        GlobalVariable variable = variableRepository.findById(projectId, name)
                .orElseThrow(() -> BizException.variableNotFound(name));
        return variableConverter.toDTO(variable);
    }

    @Transactional(readOnly = true)
    public PageResult<VariableDTO> getVariablePage(String projectId, PageRequest request) {
        List<GlobalVariable> allVariables = variableRepository.findAll(projectId);
        return paginate(allVariables, request, variableConverter::toDTO);
    }

    @Transactional
    public VariableDTO createVariable(String projectId, VariableDTO dto) {
        if (variableRepository.existsById(projectId, dto.getName())) {
            throw BizException.validateFailed("变量名已存在: " + dto.getName());
        }
        GlobalVariable variable = variableConverter.toEntity(dto);
        variable.setCurrentValue(variable.getDefaultValue());

        GlobalVariable saved = variableRepository.save(projectId, variable);
        log.info("创建变量: project={}, name={}", projectId, saved.getName());
        return variableConverter.toDTO(saved);
    }

    @Transactional
    public VariableDTO updateVariable(String projectId, String id, VariableDTO dto) {
        GlobalVariable existing = variableRepository.findById(projectId, id)
                .orElseThrow(() -> BizException.variableNotFound(id));

        if (!existing.getEditable()) {
            throw BizException.validateFailed("变量不可编辑: " + existing.getName());
        }

        GlobalVariable updated = variableConverter.toEntity(dto);
        updated.setId(id);
        updated.setCurrentValue(existing.getCurrentValue());

        GlobalVariable saved = variableRepository.save(projectId, updated);
        log.info("更新变量: project={}, name={}", projectId, saved.getName());
        return variableConverter.toDTO(saved);
    }

    @Transactional
    public void deleteVariable(String projectId, String id) {
        if (!variableRepository.existsById(projectId, id)) {
            throw BizException.variableNotFound(id);
        }
        variableRepository.deleteById(projectId, id);
        log.info("删除变量: project={}, name={}", projectId, id);
    }

    @Transactional
    public VariableDTO setVariableValue(String projectId, String id, String value) {
        GlobalVariable variable = variableRepository.findById(projectId, id)
                .orElseThrow(() -> BizException.variableNotFound(id));

        if (!variable.getEditable()) {
            throw BizException.validateFailed("变量不可编辑: " + variable.getName());
        }

        variable.setCurrentValue(value);
        GlobalVariable saved = variableRepository.save(projectId, variable);
        log.info("设置变量值: project={}, name={}, value={}", projectId, variable.getName(), value);
        return variableConverter.toDTO(saved);
    }

    @Transactional(readOnly = true)
    public String getVariableValue(String projectId, String name) {
        GlobalVariable variable = variableRepository.findByName(projectId, name)
                .orElseThrow(() -> BizException.variableNotFound(name));
        return variable.getCurrentValue();
    }

    @Transactional(readOnly = true)
    public VariableTreeDTO getVariableTree(String projectId) {
        Map<String, Object> globalVars = new HashMap<>();
        variableRepository.findByEnabled(projectId, true).forEach(v ->
                globalVars.put(v.getName(), v.getCurrentValue()));

        return VariableTreeDTO.builder()
                .globalVariables(globalVars)
                .deviceVariables(new HashMap<>())
                .nodeOutputVariables(new HashMap<>())
                .build();
    }

    @Transactional(readOnly = true)
    public String resolveVariablePath(String projectId, String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }

        String[] parts = path.split("\\.");
        if (parts.length < 2) {
            return null;
        }

        String prefix = parts[0];
        String varName = parts[1];

        return switch (prefix) {
            case "global" -> getVariableValue(projectId, varName);
            default -> null;
        };
    }

    public VariableDTO getVariableById(String projectId, String id) {
        GlobalVariable variable = variableRepository.findById(projectId, id)
                .orElseThrow(() -> BizException.variableNotFound(id));
        return variableConverter.toDTO(variable);
    }

    private <S, T> PageResult<T> paginate(List<S> source, PageRequest request, java.util.function.Function<S, T> converter) {
        int pageNum = request.getValidPageNum();
        int pageSize = request.getValidPageSize();
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, source.size());

        List<T> pagedList;
        if (fromIndex >= source.size()) {
            pagedList = List.of();
        } else {
            pagedList = source.subList(fromIndex, toIndex).stream()
                    .map(converter)
                    .collect(Collectors.toList());
        }

        return PageResult.of(pagedList, source.size(), pageNum, pageSize);
    }
}
