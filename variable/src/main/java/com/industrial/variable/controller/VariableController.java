package com.industrial.variable.controller;

import com.industrial.common.AjaxResult;
import com.industrial.common.PageRequest;
import com.industrial.common.PageResult;
import com.industrial.variable.dto.VariableDTO;
import com.industrial.variable.dto.VariableTreeDTO;
import com.industrial.variable.service.VariableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 全局变量控制器
 */
@Slf4j
@RestController
@RequestMapping("/variables/{projectId}")
@RequiredArgsConstructor
public class VariableController {

    private final VariableService variableService;

    @GetMapping("/page")
    public AjaxResult<PageResult<VariableDTO>> getVariablePage(@PathVariable String projectId, PageRequest request) {
        PageResult<VariableDTO> page = variableService.getVariablePage(projectId, request);
        return AjaxResult.page(page);
    }

    @GetMapping("/getList")
    public AjaxResult<List<VariableDTO>> getAllVariables(@PathVariable String projectId) {
        List<VariableDTO> variables = variableService.getAllVariables(projectId);
        return AjaxResult.success(variables);
    }

    @GetMapping("/enabled")
    public AjaxResult<List<VariableDTO>> getEnabledVariables(@PathVariable String projectId) {
        List<VariableDTO> variables = variableService.getEnabledVariables(projectId);
        return AjaxResult.success(variables);
    }

    @GetMapping("/type/{dataType}")
    public AjaxResult<List<VariableDTO>> getVariablesByType(@PathVariable String projectId, @PathVariable String dataType) {
        List<VariableDTO> variables = variableService.getVariablesByType(projectId, dataType);
        return AjaxResult.success(variables);
    }

    @GetMapping("/{id}")
    public AjaxResult<VariableDTO> getVariable(@PathVariable String projectId, @PathVariable String id) {
        VariableDTO variable = variableService.getVariableById(projectId, id);
        return AjaxResult.success(variable);
    }

    @GetMapping("/byName/{name}")
    public AjaxResult<VariableDTO> getVariableByName(@PathVariable String projectId, @PathVariable String name) {
        VariableDTO variable = variableService.getVariable(projectId, name);
        return AjaxResult.success(variable);
    }

    @GetMapping("/tree")
    public AjaxResult<VariableTreeDTO> getVariableTree(@PathVariable String projectId) {
        VariableTreeDTO tree = variableService.getVariableTree(projectId);
        return AjaxResult.success(tree);
    }

    @GetMapping("/resolve")
    public AjaxResult<String> resolveVariable(@PathVariable String projectId, @RequestParam String path) {
        String value = variableService.resolveVariablePath(projectId, path);
        return AjaxResult.success(value);
    }

    @GetMapping("/value")
    public AjaxResult<Map<String, String>> getVariableValue(@PathVariable String projectId, @RequestParam String name) {
        String value = variableService.getVariableValue(projectId, name);
        return AjaxResult.success(Map.of("name", name, "value", value));
    }

    @PostMapping("/save")
    public AjaxResult<VariableDTO> createVariable(@PathVariable String projectId, @RequestBody @Valid VariableDTO variable) {
        VariableDTO created = variableService.createVariable(projectId, variable);
        return AjaxResult.success("Create variable success", created);
    }

    @PutMapping("/{id}")
    public AjaxResult<VariableDTO> updateVariable(
            @PathVariable String projectId,
            @PathVariable String id,
            @RequestBody @Valid VariableDTO variable) {
        VariableDTO updated = variableService.updateVariable(projectId, id, variable);
        return AjaxResult.success("Update variable success", updated);
    }

    @DeleteMapping("/{id}")
    public AjaxResult<Void> deleteVariable(@PathVariable String projectId, @PathVariable String id) {
        variableService.deleteVariable(projectId, id);
        return AjaxResult.<Void>success("Delete variable success", null);
    }

    @PostMapping("/{id}/value")
    public AjaxResult<VariableDTO> setVariableValue(
            @PathVariable String projectId,
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        VariableDTO variable = variableService.setVariableValue(projectId, id, body.get("value"));
        return AjaxResult.success("Set variable value success", variable);
    }
}
