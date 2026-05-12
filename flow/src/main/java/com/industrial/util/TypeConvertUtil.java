package com.industrial.util;

import org.apache.commons.lang3.math.NumberUtils;

/**
 * 类型转换工具类
 * 保留核心业务逻辑，移除可由Apache Commons Lang3替代的方法
 */
public final class TypeConvertUtil {

    private TypeConvertUtil() {
    }

    public static long toLong(Object value) {
        return toLong(value, 0L);
    }

    public static long toLong(Object value, long defaultVal) {
        if (value == null) return defaultVal;
        if (value instanceof Number) return ((Number) value).longValue();
        return NumberUtils.toLong(String.valueOf(value), defaultVal);
    }

    public static int toInt(Object value) {
        return toInt(value, 0);
    }

    public static int toInt(Object value, int defaultVal) {
        if (value == null) return defaultVal;
        if (value instanceof Number) return ((Number) value).intValue();
        return NumberUtils.toInt(String.valueOf(value), defaultVal);
    }

    public static double toDouble(Object value) {
        return toDouble(value, 0.0);
    }

    public static double toDouble(Object value, double defaultVal) {
        if (value == null) return defaultVal;
        if (value instanceof Number) return ((Number) value).doubleValue();
        return NumberUtils.toDouble(String.valueOf(value), defaultVal);
    }

    public static float toFloat(Object value) {
        return toFloat(value, 0.0f);
    }

    public static float toFloat(Object value, float defaultVal) {
        if (value == null) return defaultVal;
        if (value instanceof Number) return ((Number) value).floatValue();
        return (float) NumberUtils.toDouble(String.valueOf(value), defaultVal);
    }

    /**
     * 转换为布尔值
     * 业务逻辑：支持 "true", "1", "yes", "on" 等多种格式
     */
    public static boolean toBoolean(Object value) {
        return toBoolean(value, false);
    }

    public static boolean toBoolean(Object value, boolean defaultVal) {
        if (value == null) return defaultVal;
        if (value instanceof Boolean) return (Boolean) value;
        String str = String.valueOf(value).toLowerCase();
        return "true".equals(str) || "1".equals(str) || "yes".equals(str) || "on".equals(str);
    }

    public static String toString(Object value) {
        return toString(value, "");
    }

    public static String toString(Object value, String defaultVal) {
        if (value == null) return defaultVal;
        return String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    public static <T> T cast(Object value) {
        return value == null ? null : (T) value;
    }

    @SuppressWarnings("unchecked")
    public static <T> T cast(Object value, Class<T> targetType) {
        if (value == null) return null;
        if (targetType.isInstance(value)) return (T) value;
        if (targetType == String.class) return (T) String.valueOf(value);
        if (targetType == Long.class || targetType == long.class) return (T) Long.valueOf(toLong(value));
        if (targetType == Integer.class || targetType == int.class) return (T) Integer.valueOf(toInt(value));
        if (targetType == Double.class || targetType == double.class) return (T) Double.valueOf(toDouble(value));
        if (targetType == Float.class || targetType == float.class) return (T) Float.valueOf(toFloat(value));
        if (targetType == Boolean.class || targetType == boolean.class) return (T) Boolean.valueOf(toBoolean(value));
        return (T) value;
    }

    public static boolean hasValue(Object value) {
        if (value == null) return false;
        if (value instanceof String) return !((String) value).trim().isEmpty();
        return true;
    }
}
