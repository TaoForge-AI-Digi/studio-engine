package com.industrial.common.enums;

/**
 * Modbus功能码枚举
 */
public enum ModbusFunctionCodeEnum {

    READ_COILS(1, "读线圈"),
    READ_DISCRETE_INPUTS(2, "读离散输入"),
    READ_HOLDING_REGISTERS(3, "读保持寄存器"),
    READ_INPUT_REGISTERS(4, "读输入寄存器"),

    WRITE_SINGLE_COIL(5, "写单线圈"),
    WRITE_SINGLE_REGISTER(6, "写单寄存器"),
    WRITE_MULTIPLE_COILS(15, "写多线圈"),
    WRITE_MULTIPLE_REGISTERS(16, "写多寄存器");

    private final int code;
    private final String desc;

    ModbusFunctionCodeEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static ModbusFunctionCodeEnum fromCode(int code) {
        for (ModbusFunctionCodeEnum fc : values()) {
            if (fc.code == code) {
                return fc;
            }
        }
        throw new IllegalArgumentException("不支持的功能码: " + code);
    }
}
