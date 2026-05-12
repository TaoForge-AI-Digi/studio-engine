package com.industrial.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.industrial.common.exception.FlowException;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.util.List;

/**
 * JSON文件读写工具类
 * 提供统一的JSON文件读取和写入操作
 */
@Slf4j
public final class JsonFileReader {

    private JsonFileReader() {
    }

    /**
     * 读取JSON文件并解析为指定类型
     */
    public static <T> T read(String filePath, Class<T> clazz) {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            log.warn("JSON文件不存在: {}", filePath);
            return null;
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            return JSON.parseObject(content, clazz);
        } catch (IOException e) {
            log.error("读取JSON文件失败: {}, 错误: {}", filePath, e.getMessage());
            throw FlowException.recordReadFailed("读取JSON文件失败: " + filePath, e);
        }
    }

    /**
     * 读取JSON文件并解析为泛型类型
     */
    public static <T> T read(String filePath, TypeReference<T> typeRef) {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            log.warn("JSON文件不存在: {}", filePath);
            return null;
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            return JSON.parseObject(content, typeRef);
        } catch (IOException e) {
            log.error("读取JSON文件失败: {}, 错误: {}", filePath, e.getMessage());
            throw FlowException.recordReadFailed("读取JSON文件失败: " + filePath, e);
        }
    }

    /**
     * 写入对象到JSON文件
     */
    public static void write(String filePath, Object object) {
        try {
            Path path = Paths.get(filePath);
            Files.createDirectories(path.getParent());
            String content = JSON.toJSONString(object);
            Files.writeString(path, content, StandardCharsets.UTF_8);
            log.debug("JSON文件写入成功: {}", filePath);
        } catch (IOException e) {
            log.error("写入JSON文件失败: {}, 错误: {}", filePath, e.getMessage());
            throw FlowException.recordSaveFailed("写入JSON文件失败: " + filePath, e);
        }
    }

    /**
     * 读取JSON文件为原始字符串
     */
    public static String readAsString(String filePath) {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            return null;
        }
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("读取JSON文件失败: {}, 错误: {}", filePath, e.getMessage());
            throw FlowException.recordReadFailed("读取JSON文件失败: " + filePath, e);
        }
    }

    /**
     * 获取文件最后修改时间
     */
    public static long getLastModifiedTime(String filePath) {
        try {
            Path path = Paths.get(filePath);
            if (Files.exists(path)) {
                FileTime lastModifiedTime = Files.getLastModifiedTime(path);
                return lastModifiedTime.toMillis();
            }
        } catch (IOException e) {
            log.warn("获取文件修改时间失败: {}", filePath, e);
        }
        return 0;
    }

    /**
     * 检查文件是否存在
     */
    public static boolean exists(String filePath) {
        return Files.exists(Paths.get(filePath));
    }

    /**
     * 创建目录（如果不存在）
     */
    public static void ensureParentExists(String filePath) {
        try {
            Path path = Paths.get(filePath);
            Path parent = path.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            log.error("创建目录失败: {}", filePath, e);
        }
    }

    /**
     * 删除文件
     */
    public static boolean delete(String filePath) {
        try {
            Path path = Paths.get(filePath);
            if (Files.exists(path)) {
                Files.delete(path);
                log.debug("文件删除成功: {}", filePath);
                return true;
            }
            return false;
        } catch (IOException e) {
            log.error("删除文件失败: {}, 错误: {}", filePath, e.getMessage());
            return false;
        }
    }

    /**
     * 列出目录下的所有文件
     */
    public static List<java.io.File> listFiles(String directoryPath) {
        java.io.File directory = new java.io.File(directoryPath);
        if (!directory.exists() || !directory.isDirectory()) {
            return List.of();
        }
        java.io.File[] files = directory.listFiles();
        return files != null ? List.of(files) : List.of();
    }

    public static void ensureDirectoryExists(String directoryPath) {
        try {
            Path path = Paths.get(directoryPath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }
        } catch (IOException e) {
            log.error("创建目录失败: {}, 错误: {}", directoryPath, e.getMessage());
            throw FlowException.recordSaveFailed("创建目录失败: " + directoryPath, e);
        }
    }
}
