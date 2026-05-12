package com.industrial.device.service;

import com.industrial.device.entity.Device;
import com.industrial.device.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 设备索引服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceIndexService {

    private final DeviceRepository deviceRepository;

    private final Map<String, Device> deviceCache = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> projectDeviceMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void initializeIndex() {
        rebuildIndex();
    }

    public synchronized void rebuildIndex() {
        deviceCache.clear();
        projectDeviceMap.clear();

        List<String> allProjects = getAllProjects();

        for (String projectId : allProjects) {
            try {
                List<Device> devices = deviceRepository.findAll(projectId);
                for (Device device : devices) {
                    deviceCache.put(device.getId(), device);
                    projectDeviceMap.computeIfAbsent(projectId, k -> new HashSet<>()).add(device.getId());
                }
            } catch (Exception e) {
                log.error("为项目 {} 建立设备索引时出错", projectId, e);
            }
        }

        log.info("设备索引重建完成, 设备总数: {}", deviceCache.size());
    }

    private List<String> getAllProjects() {
        return deviceRepository.getAllProjects();
    }

    public Optional<Device> findDeviceById(String deviceId) {
        return Optional.ofNullable(deviceCache.get(deviceId));
    }

    public Optional<Device> findDeviceById(String deviceId, String projectId) {
        if (projectId != null) {
            Set<String> projectDevices = projectDeviceMap.get(projectId);
            if (projectDevices != null && projectDevices.contains(deviceId)) {
                return Optional.ofNullable(deviceCache.get(deviceId));
            }
            return Optional.empty();
        } else {
            return Optional.ofNullable(deviceCache.get(deviceId));
        }
    }

    public void updateDeviceCache(String projectId, Device device) {
        deviceCache.put(device.getId(), device);
        projectDeviceMap.computeIfAbsent(projectId, k -> new HashSet<>()).add(device.getId());
    }

    public void removeDeviceFromCache(String projectId, String deviceId) {
        deviceCache.remove(deviceId);
        Set<String> projectDevices = projectDeviceMap.get(projectId);
        if (projectDevices != null) {
            projectDevices.remove(deviceId);
        }
    }
}
