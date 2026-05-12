package com.industrial.common.enums;

/**
 * 访问模式枚举
 */
public enum AccessMode {
    
    READ_ONLY("read", "只读"),
    WRITE_ONLY("write", "只写"),
    READ_WRITE("readWrite", "读写");
    
    private final String code;
    private final String description;
    
    AccessMode(String code, String description) {
        this.code = code;
        this.description = description;
    }
    
    public String getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static AccessMode getByCode(String code) {
        if (code == null) {
            return READ_ONLY;
        }
        for (AccessMode mode : values()) {
            if (mode.code.equalsIgnoreCase(code)) {
                return mode;
            }
        }
        return READ_ONLY;
    }
}
