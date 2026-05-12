package com.industrial.device.controller;

import com.industrial.common.AjaxResult;
import com.industrial.common.PageRequest;
import com.industrial.common.PageResult;
import com.industrial.device.dto.ConnectionTestResultDTO;
import com.industrial.device.entity.Device;
import com.industrial.device.service.DeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 设备控制器
 */
@Slf4j
@RestController
@RequestMapping("/devices/{projectId}")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @GetMapping("/page")
    public AjaxResult<PageResult<Device>> getDevicePage(@PathVariable String projectId, PageRequest request) {
        PageResult<Device> page = deviceService.getDevicePage(projectId, request);
        return AjaxResult.page(page);
    }

    @GetMapping("/getList")
    public AjaxResult<List<Device>> getAllDevices(@PathVariable String projectId) {
        List<Device> devices = deviceService.getAllDevices(projectId);
        return AjaxResult.success(devices);
    }

    @GetMapping("/{id}")
    public AjaxResult<Device> getDeviceById(@PathVariable String projectId, @PathVariable String id) {
        Device device = deviceService.getDeviceById(id, projectId);
        return AjaxResult.success(device);
    }

    @GetMapping("/protocol/{protocol}")
    public AjaxResult<List<Device>> getDevicesByProtocol(@PathVariable String projectId, @PathVariable String protocol) {
        List<Device> devices = deviceService.getDevicesByProtocol(protocol, projectId);
        return AjaxResult.success(devices);
    }

    @GetMapping("/enabled")
    public AjaxResult<List<Device>> getEnabledDevices(@PathVariable String projectId) {
        List<Device> devices = deviceService.getEnabledDevices(projectId);
        return AjaxResult.success(devices);
    }

    @GetMapping("/online")
    public AjaxResult<List<Device>> getOnlineDevices(@PathVariable String projectId) {
        List<Device> devices = deviceService.getOnlineDevices(projectId);
        return AjaxResult.success(devices);
    }

    @GetMapping("/search")
    public AjaxResult<PageResult<Device>> searchDevices(
            @PathVariable String projectId,
            @RequestParam String keyword,
            PageRequest request) {
        PageResult<Device> page = deviceService.searchDevices(projectId, keyword, request);
        return AjaxResult.page(page);
    }

    @PostMapping("/save")
    public AjaxResult<Device> createDevice(@PathVariable String projectId, @RequestBody Device device) {
        Device created = deviceService.createDevice(projectId, device);
        return AjaxResult.success("Create device success", created);
    }

    @PutMapping("/{id}")
    public AjaxResult<Device> updateDevice(
            @PathVariable String projectId,
            @PathVariable String id,
            @RequestBody @Valid Device device) {
        Device updated = deviceService.updateDevice(id, projectId, device);
        return AjaxResult.success("Update device success", updated);
    }

    @DeleteMapping("/{id}")
    public AjaxResult<Void> deleteDevice(@PathVariable String projectId, @PathVariable String id) {
        deviceService.deleteDevice(id, projectId);
        return AjaxResult.<Void>success("Delete device success", null);
    }

    @PostMapping("/{id}/enable")
    public AjaxResult<Device> enableDevice(@PathVariable String projectId, @PathVariable String id) {
        Device device = deviceService.enableDevice(id, projectId);
        return AjaxResult.success("Enable device success", device);
    }

    @PostMapping("/{id}/disable")
    public AjaxResult<Device> disableDevice(@PathVariable String projectId, @PathVariable String id) {
        Device device = deviceService.disableDevice(id, projectId);
        return AjaxResult.success("Disable device success", device);
    }

    @PostMapping("/{id}/test")
    public AjaxResult<ConnectionTestResultDTO> testConnection(@PathVariable String projectId, @PathVariable String id) {
        Device device = deviceService.getDeviceById(id, projectId);
        ConnectionTestResultDTO result = deviceService.testConnection(device);
        return AjaxResult.success(result);
    }

    @PostMapping("/test")
    public AjaxResult<ConnectionTestResultDTO> testConnectionByConfig(@PathVariable String projectId, @RequestBody Device device) {
        ConnectionTestResultDTO result = deviceService.testConnection(device);
        return AjaxResult.success(result);
    }

    @PostMapping("/{deviceId}/variables")
    public AjaxResult<Device> addVariable(
            @PathVariable String projectId,
            @PathVariable String deviceId,
            @RequestBody Map<String, Object> variable) {
        Device device = deviceService.addVariable(projectId, deviceId, variable);
        return AjaxResult.success("Add variable success", device);
    }

    @PutMapping("/{deviceId}/variables/{varId}")
    public AjaxResult<Device> updateVariable(
            @PathVariable String projectId,
            @PathVariable String deviceId,
            @PathVariable String varId,
            @RequestBody Map<String, Object> variable) {
        Device device = deviceService.updateVariable(projectId, deviceId, varId, variable);
        return AjaxResult.success("Update variable success", device);
    }

    @DeleteMapping("/{deviceId}/variables/{varId}")
    public AjaxResult<Device> removeVariable(
            @PathVariable String projectId,
            @PathVariable String deviceId,
            @PathVariable String varId) {
        Device device = deviceService.removeVariable(projectId, deviceId, varId);
        return AjaxResult.success("Remove variable success", device);
    }

    @GetMapping("/{id}/read/{variableName}")
    public AjaxResult<Object> readVariable(
            @PathVariable String projectId,
            @PathVariable String id,
            @PathVariable String variableName) {
        Object value = deviceService.readVariable(id, projectId, variableName);
        return AjaxResult.success(value);
    }

    @PostMapping("/{id}/read")
    public AjaxResult<Map<String, Object>> readVariables(
            @PathVariable String projectId,
            @PathVariable String id,
            @RequestBody List<String> variableNames) {
        Map<String, Object> values = deviceService.readVariables(id, projectId, variableNames);
        return AjaxResult.success(values);
    }

    @PostMapping("/{id}/write/{variableName}")
    public AjaxResult<Void> writeVariable(
            @PathVariable String projectId,
            @PathVariable String id,
            @PathVariable String variableName,
            @RequestBody Object value) {
        deviceService.writeVariable(id, projectId, variableName, value);
        return AjaxResult.<Void>success("Write variable success", null);
    }
}
