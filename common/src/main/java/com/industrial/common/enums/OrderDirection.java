package com.industrial.common.enums;

/**
 * 排序方向枚举
 */
public enum OrderDirection {
    
    ASC("asc", "升序"),
    DESC("desc", "降序");
    
    private final String code;
    private final String description;
    
    OrderDirection(String code, String description) {
        this.code = code;
        this.description = description;
    }
    
    public String getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static OrderDirection getByCode(String code) {
        if (code == null) {
            return ASC;
        }
        for (OrderDirection direction : values()) {
            if (direction.code.equalsIgnoreCase(code)) {
                return direction;
            }
        }
        return ASC;
    }
}
