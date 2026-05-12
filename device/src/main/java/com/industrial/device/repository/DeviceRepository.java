package com.industrial.device.repository;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.industrial.device.entity.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 设备仓库
 */
@Slf4j
@Repository
public class DeviceRepository {

    private static final Pattern NANOS_PATTERN = Pattern.compile(
            "(\"\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.)(\\d{7,})(-?\")?"
    );

    private static final Map<String, Function<String, Device>> PROTOCOL_PARSERS = Map.of(
            "modbus_tcp_server", content -> JSON.parseObject(content).toJavaObject(DeviceModbusTcpServer.class),
            "modbus_tcp", content -> JSON.parseObject(content).toJavaObject(DeviceModbusTcp.class),
            "ttl", content -> JSON.parseObject(content).toJavaObject(DeviceTtl.class),
            "mqtt", content -> JSON.parseObject(content).toJavaObject(DeviceMqtt.class),
            "tcp", content -> JSON.parseObject(content).toJavaObject(DeviceTcp.class),
            "modbus_rtu", content -> JSON.parseObject(content).toJavaObject(DeviceModbusRtu.class),
            "http", content -> JSON.parseObject(content).toJavaObject(DeviceHttp.class),
            "https", content -> JSON.parseObject(content).toJavaObject(DeviceHttp.class)
    );

    private final Path baseDataPath;

    public DeviceRepository(@Value("${app.data.path:./data}") String dataPath) {
        this.baseDataPath = Paths.get(dataPath).toAbsolutePath();
    }

    private Path getProjectDevicesFolder(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IllegalArgumentException("Project ID cannot be null or empty");
        }
        return baseDataPath.resolve("projects").resolve(projectId).resolve("devices");
    }

    private Path getDeviceFile(String id, String projectId) {
        Path projectDevicesFolder = getProjectDevicesFolder(projectId);
        return projectDevicesFolder.resolve(id + ".json");
    }

    public void init(String projectId) {
        try {
            Path projectDevicesFolder = getProjectDevicesFolder(projectId);
            if (!Files.exists(projectDevicesFolder)) {
                Files.createDirectories(projectDevicesFolder);
            }
        } catch (IOException e) {
            log.error("为项目 {} 初始化设备目录失败", projectId, e);
            throw new RuntimeException("Failed to initialize devices directory for project: " + projectId, e);
        }
    }

    private void ensureInitialized(String projectId) {
        Path projectDevicesFolder = getProjectDevicesFolder(projectId);
        if (!Files.exists(projectDevicesFolder)) {
            init(projectId);
        }
    }

    public List<Device> findAll(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            log.warn("项目ID为空或null");
            return Collections.emptyList();
        }

        ensureInitialized(projectId);
        try {
            Path projectDevicesFolder = getProjectDevicesFolder(projectId);

            if (!Files.exists(projectDevicesFolder) || !Files.isDirectory(projectDevicesFolder)) {
                log.warn("项目设备目录不存在: {}", projectDevicesFolder);
                return Collections.emptyList();
            }

            return Files.list(projectDevicesFolder)
                    .filter(p -> p.toString().toLowerCase().endsWith(".json"))
                    .map(this::getDevice)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error("查询项目 {} 的所有设备失败", projectId, e);
            return Collections.emptyList();
        }
    }

    private Device getDevice(Path p) {
        try {
            String content = Files.readString(p);
            content = normalizeDateTimeFormat(content);

            JSONObject jsonObject = JSON.parseObject(content);
            String protocol = jsonObject.getString("protocol");

            Function<String, Device> parser = PROTOCOL_PARSERS.get(protocol.toLowerCase());
            if (parser == null) {
                log.warn("未知协议: '{}', 跳过文件: {}", protocol, p);
                return null;
            }

            try {
                return parser.apply(content);
            } catch (ClassCastException | IllegalArgumentException e) {
                log.error("将JSON转换为设备类型失败，协议 '{}' 文件: {}", protocol, p, e);
                return null;
            }
        } catch (Exception e) {
            log.error("解析设备文件失败: {}", p, e);
            return null;
        }
    }

    public Optional<Device> findById(String id, String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return Optional.empty();
        }
        ensureInitialized(projectId);
        Path file = getDeviceFile(id, projectId);
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        return Optional.of(getDevice(file));
    }

    public boolean existsById(String id, String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return false;
        }
        Path file = getDeviceFile(id, projectId);
        return Files.exists(file);
    }

    public List<Device> findByProtocol(String protocol, String projectId) {
        return findAll(projectId).stream()
                .filter(d -> protocol != null && protocol.equals(d.getProtocol()))
                .collect(Collectors.toList());
    }

    public List<Device> findByEnabled(Boolean enabled, String projectId) {
        return findAll(projectId).stream()
                .filter(d -> enabled != null && enabled.equals(d.getEnabled()))
                .collect(Collectors.toList());
    }

    public List<Device> findEnabledByProtocol(String protocol, String projectId) {
        return findAll(projectId).stream()
                .filter(d -> protocol != null && protocol.equals(d.getProtocol()) && Boolean.TRUE.equals(d.getEnabled()))
                .toList();
    }

    public List<Device> findOnlineDevices(String projectId) {
        return findAll(projectId).stream()
                .filter(d -> Boolean.TRUE.equals(d.getOnline()))
                .toList();
    }

    public List<Device> findByNameContaining(String name, String projectId) {
        if (name == null) {
            return Collections.emptyList();
        }
        String keyword = name.toLowerCase();
        return findAll(projectId).stream()
                .filter(d -> d.getName() != null && d.getName().toLowerCase().contains(keyword))
                .toList();
    }

    public Device save(Device device, String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
          projectId = "1";
        }
        ensureInitialized(projectId);
        try {
            if (device.getId() == null || device.getId().isEmpty()) {
                device.setId(UUID.randomUUID().toString().replace("-", ""));
                device.onCreate();
            } else {
                device.onUpdate();
            }

            Path file = getDeviceFile(device.getId(), projectId);
            String json = JSON.toJSONString(device, SerializerFeature.DisableCircularReferenceDetect);
            Files.writeString(file, json);

            return device;
        } catch (IOException e) {
            log.error("保存设备失败: id={}, project={}", device.getId(), projectId, e);
            throw new RuntimeException("Failed to save device", e);
        }
    }

    public void deleteById(String id, String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return;
        }
        ensureInitialized(projectId);
        Path file = getDeviceFile(id, projectId);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.error("删除设备失败: id={}, project={}", id, projectId, e);
            throw new RuntimeException("Failed to delete device", e);
        }
    }

    public long count(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return 0;
        }
        ensureInitialized(projectId);
        try {
            Path projectDevicesFolder = getProjectDevicesFolder(projectId);
            if (!Files.exists(projectDevicesFolder) || !Files.isDirectory(projectDevicesFolder)) {
                return 0;
            }
            return Files.list(projectDevicesFolder)
                    .filter(p -> p.toString().toLowerCase().endsWith(".json"))
                    .count();
        } catch (IOException e) {
            log.error("统计项目 {} 的设备数量失败", projectId, e);
            return 0;
        }
    }

    public void deleteAll(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) {
            return;
        }
        ensureInitialized(projectId);
        try {
            Path projectDevicesFolder = getProjectDevicesFolder(projectId);
            if (!Files.exists(projectDevicesFolder) || !Files.isDirectory(projectDevicesFolder)) {
                return;
            }
            Files.list(projectDevicesFolder)
                    .filter(p -> p.toString().toLowerCase().endsWith(".json"))
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            log.error("删除设备文件失败: {}", p);
                        }
                    });
        } catch (IOException e) {
            log.error("清空项目 {} 的设备目录失败", projectId, e);
            throw new RuntimeException("Failed to clear devices directory", e);
        }
    }

    public List<Device> searchByName(String keyword, String projectId) {
        if (keyword == null) {
            return Collections.emptyList();
        }
        String searchKey = keyword.toLowerCase();
        return findAll(projectId).stream()
                .filter(d -> d.getName() != null && d.getName().toLowerCase().contains(searchKey))
                .collect(Collectors.toList());
    }

    private String normalizeDateTimeFormat(String content) {
        if (content == null || !content.contains(".")) {
            return content;
        }
        Matcher matcher = NANOS_PATTERN.matcher(content);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String decimalPart = matcher.group(2);
            String suffix = matcher.group(3) != null ? matcher.group(3) : "";
            String truncated = decimalPart.substring(0, 6);
            matcher.appendReplacement(sb, matcher.group(1) + truncated + suffix);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public List<String> getAllProjects() {
        Path projectBasePath = baseDataPath.resolve("projects");
        try {
            if (!Files.exists(projectBasePath) || !Files.isDirectory(projectBasePath)) {
                return Collections.emptyList();
            }

            return Files.list(projectBasePath)
                    .filter(Files::isDirectory)
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList());

        } catch (IOException e) {
            log.error("列出项目失败", e);
            return Collections.emptyList();
        }
    }
}
