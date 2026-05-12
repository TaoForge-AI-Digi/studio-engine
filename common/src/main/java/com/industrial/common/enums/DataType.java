package com.industrial.common.enums;

/**
 * 数据类型枚举
 */
public enum DataType {
    
    STRING("string", "字符串"),
    INT16("int16", "16位整数"),
    INT32("int32", "32位整数"),
    INT64("int64", "64位整数"),
    FLOAT("float", "浮点数"),
    DOUBLE("double", "双精度浮点数"),
    BOOL("bool", "布尔值"),
    BYTES("bytes", "字节数组"),
    JSON("json", "JSON对象");
    
    private final String code;
    private final String description;
    
    DataType(String code, String description) {
        this.code = code;
        this.description = description;
    }
    
    public String getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static DataType getByCode(String code) {
        if (code == null) {
            return STRING;
        }
        for (DataType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return STRING;
    }
}
