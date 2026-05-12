package com.industrial.common.config;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.parser.ParserConfig;
import com.alibaba.fastjson.serializer.SerializerFeature;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * Fastjson全局配置
 */
@Configuration
public class FastjsonConfig {
    
    /** 日期时间格式化器 */
    private static final String DATE_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    
    @PostConstruct
    public void init() {
        // 全局配置
        ParserConfig.getGlobalInstance().setSafeMode(false);
        ParserConfig.getGlobalInstance().setAutoTypeSupport(true);
        
        // 配置全局日期格式
        JSON.DEFFAULT_DATE_FORMAT = DATE_TIME_FORMAT;
        
        // 设置序列化特性
        JSON.DEFAULT_GENERATE_FEATURE |= SerializerFeature.WriteDateUseDateFormat.getMask();
        JSON.DEFAULT_GENERATE_FEATURE |= SerializerFeature.WriteMapNullValue.getMask();
    }
    
    /**
     * 解析日期时间
     */
    public static java.time.LocalDateTime parseDateTime(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        text = text.trim();
        try {
            return java.time.LocalDateTime.parse(text, java.time.format.DateTimeFormatter.ofPattern(DATE_TIME_FORMAT));
        } catch (Exception e) {
            try {
                if (text.contains(".")) {
                    String[] parts = text.split("\\.");
                    if (parts.length >= 2) {
                        String nanos = parts[1];
                        if (nanos.length() > 6) {
                            nanos = nanos.substring(0, 6);
                        }
                        text = parts[0] + "." + nanos;
                    }
                    return java.time.LocalDateTime.parse(text, 
                        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS"));
                }
            } catch (Exception ignored) {
            }
            throw new RuntimeException("无法解析日期时间: " + text, e);
        }
    }
    
    /**
     * 格式化日期时间
     */
    public static String formatDateTime(java.time.LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.format(java.time.format.DateTimeFormatter.ofPattern(DATE_TIME_FORMAT));
    }
}
