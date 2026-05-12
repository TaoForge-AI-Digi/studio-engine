package com.industrial.util;

import com.industrial.common.BizException;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * ============================================================
 * Modbus变量属性提取工具类 (Modbus Variable Helper)
 * ============================================================
 *
 * 【职责说明】
 * ModbusVariableHelper 是一个 Modbus 变量属性提取工具类，
 * 统一处理变量属性提取，支持 DeviceModbusTcp.Variable 和 Map 两种类型。
 *
 * 【设计背景】
 *
 * 在工业物联网场景中，Modbus 变量可能来自不同的数据源：
 * - 运行时对象: DeviceModbusTcp.Variable
 * - JSON 配置: Map<String, Object>
 *
 * 该工具类提供统一的访问接口，屏蔽底层类型差异。
 *
 * 【支持的数据类型】
 *
 * | 数据类型 | 说明 | 寄存器个数 |
 * |----------|------|------------|
 * | INT16 | 16位有符号整数 | 1 |
 * | UINT16 | 16位无符号整数 | 1 |
 * | INT32 | 32位有符号整数 | 2 |
 * | UINT32 | 32位无符号整数 | 2 |
 * | INT64 | 64位有符号整数 | 4 |
 * | UINT64 | 64位无符号整数 | 4 |
 * | FLOAT | 32位浮点数 | 2 |
 * | DOUBLE | 64位浮点数 | 4 |
 * | STRING | 字符串 | 可变 |
 *
 * 【Modbus 地址体系】
 *
 * Modbus 协议使用不同的地址前缀表示不同类型：
 *
 * | 地址前缀 | 类型 | 访问方式 | 功能码 |
 * |----------|------|----------|--------|
 * | 0xxxx | 线圈 (Coils) | 读写 | 01, 05, 15 |
 * | 1xxxx | 离散输入 (Discrete Inputs) | 只读 | 02 |
 * | 3xxxx | 输入寄存器 (Input Registers) | 只读 | 04 |
 * | 4xxxx | 保持寄存器 (Holding Registers) | 读写 | 03, 06, 16 |
 *
 * 【点位地址转换规则】
 *
 * 点位地址转换为寄存器地址的规则：
 *
 * | 点位地址 | 基础寄存器地址 | 说明 |
 * |----------|----------------|------|
 * | 40001 | 0 | 4xxxx - 40001 |
 * | 40010 | 9 | 4xxxx - 40001 |
 * | 30001 | 0 | 3xxxx - 30001 |
 * | 30010 | 9 | 3xxxx - 30001 |
 * | 10001 | 0 | 1xxxx - 10001 |
 * | 00001 | 0 | 0xxxx - 1 |
 * | 1 | 0 | 直接地址 - 1 |
 *
 * 【地址格式支持】
 *
 * 支持多种地址格式：
 * - "40001" - 标准点位地址
 * - "4x0001" - 带前缀标记
 * - "40001:5" - 点位地址 + 偏移量
 * - "1" - 直接寄存器地址
 *
 * 【核心方法说明】
 *
 * 1. getAddress(Object variable)
 *    - 从变量中提取点位地址
 *    - 返回格式: "40001" 或 "40001:5"
 *
 * 2. getDataType(Object variable)
 *    - 提取数据类型
 *    - 默认值: "INT16"
 *
 * 3. getRegisterCount(Object variable)
 *    - 提取寄存器数量
 *    - 默认值: 1
 *
 * 4. getScale(Object variable)
 *    - 提取缩放因子
 *    - 默认值: 1.0
 *
 * 5. getOffset(Object variable)
 *    - 提取偏移量
 *    - 默认值: 0
 *
 * 6. buildReadAddress(Object variable)
 *    - 构建完整的读取地址
 *    - 计算公式: modbusPointToRegister(point) + registerOffset
 *
 * 7. modbusPointToRegister(int pointAddress)
 *    - 将点位地址转换为寄存器地址
 *    - 核心转换方法
 *
 * 【使用示例】
 *
 * ```java
 * // 从 Map 类型变量中提取属性
 * Map<String, Object> variable = Map.of(
 *     "address", "40001",
 *     "dataType", "FLOAT",
 *     "registerCount", 2,
 *     "scale", 0.1,
 *     "offset", 5
 * );
 *
 * String address = ModbusVariableHelper.getAddress(variable);      // "40001"
 * String dataType = ModbusVariableHelper.getDataType(variable);   // "FLOAT"
 * int registerCount = ModbusVariableHelper.getRegisterCount(variable);  // 2
 * double scale = ModbusVariableHelper.getScale(variable);          // 0.1
 * int offset = ModbusVariableHelper.getOffset(variable);          // 5
 *
 * int readAddress = ModbusVariableHelper.buildReadAddress(variable);  // 5
 * // 计算过程: (40001 - 40001) + 5 = 5
 * ```
 *
 * 【反射机制说明】
 *
 * 为了兼容 DeviceModbusTcp.Variable 对象，使用反射调用 getter 方法：
 * - getAddress() -> address
 * - getDataType() -> dataType
 * - getRegisterCount() -> registerCount
 * - getScale() -> scale
 * - getOffset() -> offset
 * - getName() -> name
 *
 * 反射调用失败时返回默认值，不抛出异常。
 *
 * 【注意事项】
 *
 * - 工具类设计，构造方法私有化
 * - 所有方法都是静态方法
 * - 支持两种变量类型：对象和 Map
 * - Map 类型支持多种 key 命名风格
 * - 反射失败时优雅降级
 *
 * @author Industrial Team
 * @version 1.0
 */
@Slf4j
public class ModbusVariableHelper {

    private static final String DEFAULT_DATA_TYPE = "INT16";
    private static final int DEFAULT_REGISTER_COUNT = 1;
    private static final String MODBUS_VARIABLE_CLASS = "com.industrial.device.entity.DeviceModbusTcp$Variable";

    private static Class<?> modbusVariableClass;

    static {
        try {
            modbusVariableClass = Class.forName(MODBUS_VARIABLE_CLASS);
        } catch (ClassNotFoundException e) {
            // ModbusVariableClass not available
        }
    }

    private ModbusVariableHelper() {
    }

    /**
     * 从变量对象中提取地址
     */
    public static String getAddress(Object variable) {
        if (variable == null) {
            throw BizException.validateFailed("变量对象不能为空");
        }

        if (modbusVariableClass != null && modbusVariableClass.isInstance(variable)) {
            return invokeGetter(variable, "getAddress");
        } else if (variable instanceof Map<?, ?> varMap) {
            Object address = varMap.get("address");
            if (address == null) {
                throw BizException.validateFailed("变量地址不能为空");
            }
            return address.toString();
        }
        throw BizException.validateFailed("不支持的变量类型: " + variable.getClass().getName());
    }

    /**
     * 从变量对象中提取数据类型
     */
    public static String getDataType(Object variable) {
        if (variable == null) {
            return DEFAULT_DATA_TYPE;
        }

        if (modbusVariableClass != null && modbusVariableClass.isInstance(variable)) {
            String dataType = invokeGetter(variable, "getDataType");
            return dataType != null ? dataType : DEFAULT_DATA_TYPE;
        } else if (variable instanceof Map<?, ?> varMap) {
            Object dataType = getMapValue(varMap, "type", "dataType");
            return dataType != null ? dataType.toString() : DEFAULT_DATA_TYPE;
        }
        return DEFAULT_DATA_TYPE;
    }

    /**
     * 从变量对象中提取寄存器数量
     */
    public static int getRegisterCount(Object variable) {
        if (variable == null) {
            return DEFAULT_REGISTER_COUNT;
        }

        if (modbusVariableClass != null && modbusVariableClass.isInstance(variable)) {
            Integer count = invokeGetter(variable, "getRegisterCount");
            return count != null ? count : DEFAULT_REGISTER_COUNT;
        } else if (variable instanceof Map<?, ?> varMap) {
            Object count = getMapValue(varMap, "register_count", "registerCount");
            if (count instanceof Number num) {
                return num.intValue();
            }
            return DEFAULT_REGISTER_COUNT;
        }
        return DEFAULT_REGISTER_COUNT;
    }

    /**
     * 从变量对象中提取缩放因子
     */
    public static double getScale(Object variable) {
        if (variable == null) {
            return 1.0;
        }

        if (modbusVariableClass != null && modbusVariableClass.isInstance(variable)) {
            Double scale = invokeGetter(variable, "getScale");
            return scale != null ? scale : 1.0;
        } else if (variable instanceof Map<?, ?> varMap) {
            Object scale = getMapValue(varMap, "scale", "Scale");
            if (scale instanceof Number num) {
                return num.doubleValue();
            }
            return 1.0;
        }
        return 1.0;
    }

    /**
     * 从变量对象中提取偏移量
     */
    public static int getOffset(Object variable) {
        if (variable == null) {
            return 0;
        }

        if (modbusVariableClass != null && modbusVariableClass.isInstance(variable)) {
            Integer offset = invokeGetter(variable, "getOffset");
            return offset != null ? offset : 0;
        } else if (variable instanceof Map<?, ?> varMap) {
            Object offset = getMapValue(varMap, "offset", "Offset");
            if (offset instanceof Number num) {
                return num.intValue();
            }
            return 0;
        }
        return 0;
    }

    /**
     * 从变量对象中提取变量名称
     */
    public static String getName(Object variable) {
        if (variable == null) {
            return null;
        }

        if (modbusVariableClass != null && modbusVariableClass.isInstance(variable)) {
            return invokeGetter(variable, "getName");
        } else if (variable instanceof Map<?, ?> varMap) {
            Object name = getMapValue(varMap, "name", "Name");
            return name != null ? name.toString() : null;
        }
        return null;
    }

    /**
     * 从变量对象中提取点位地址（原始值，如40001）
     */
    public static int getPointAddress(Object variable) {
        if (variable == null) {
            throw BizException.validateFailed("变量对象不能为空");
        }

        String address = getAddress(variable);
        return extractModbusPoint(address);
    }

    /**
     * 从变量对象中提取偏移量（寄存器偏移量）
     * 注意：DeviceModbusTcp.Variable 使用的是 offset 字段
     */
    public static int getRegisterOffset(Object variable) {
        if (variable == null) {
            return 0;
        }

        if (modbusVariableClass != null && modbusVariableClass.isInstance(variable)) {
            // DeviceModbusTcp.Variable 使用 offset 字段
            Integer offset = invokeGetter(variable, "getOffset");
            return offset != null ? offset : 0;
        } else if (variable instanceof Map<?, ?> varMap) {
            Object offset = getMapValue(varMap, "register_offset", "registerOffset", "offset");
            if (offset instanceof Number num) {
                return num.intValue();
            }
            return 0;
        }
        return 0;
    }

    /**
     * 构建Modbus读取地址
     * 根据点位地址、偏移量、寄存器个数和数据类型计算最终读取地址
     *
     * @param variable 变量对象
     * @return 实际的Modbus寄存器地址
     */
    public static int buildReadAddress(Object variable) {
        int pointAddress = getPointAddress(variable);
        int registerOffset = getRegisterOffset(variable);

        int baseRegister = modbusPointToRegister(pointAddress);

        int actualAddress = baseRegister + registerOffset;

        log.debug("构建Modbus地址: 点位={}, 偏移量={}, 基础寄存器={}, 最终地址={}",
                pointAddress, registerOffset, baseRegister, actualAddress);

        return actualAddress;
    }

    /**
     * 根据点位和偏移量构建Modbus地址
     *
     * @param pointAddress 点位地址（如40001）
     * @param registerOffset 寄存器偏移量
     * @return 实际的Modbus寄存器地址
     */
    public static int buildReadAddress(int pointAddress, int registerOffset) {
        int baseRegister = modbusPointToRegister(pointAddress);
        return baseRegister + registerOffset;
    }

    /**
     * 将Modbus点位地址转换为寄存器地址
     * 40001 -> 0, 40002 -> 1
     * 10001 -> 0, 10002 -> 1
     * 1 -> 0, 2 -> 1
     */
    public static int modbusPointToRegister(int pointAddress) {
        if (pointAddress >= 40001 && pointAddress <= 49999) {
            return pointAddress - 40001;
        }
        if (pointAddress >= 30001 && pointAddress <= 39999) {
            return pointAddress - 30001;
        }
        if (pointAddress >= 20001 && pointAddress <= 29999) {
            return pointAddress - 20001;
        }
        if (pointAddress >= 10001 && pointAddress <= 19999) {
            return pointAddress - 10001;
        }
        if (pointAddress >= 1 && pointAddress <= 9999) {
            return pointAddress - 1;
        }
        return pointAddress;
    }

    /**
     * 从地址字符串中提取Modbus点位
     * 支持格式: "40001", "4x0001", "40001:5" 等
     */
    public static int extractModbusPoint(String address) {
        if (address == null || address.isEmpty()) {
            throw BizException.validateFailed("地址不能为空");
        }

        String numericPart = address.replaceAll("[^0-9]", "");
        if (numericPart.isEmpty()) {
            throw BizException.validateFailed("地址格式无效: " + address);
        }

        return Integer.parseInt(numericPart);
    }

    /**
     * 根据数据类型计算所需的寄存器数量
     */
    public static int calculateRegisterCount(String dataType) {
        if (dataType == null) {
            return 1;
        }

        String upperType = dataType.toUpperCase();
        return switch (upperType) {
            case "INT64", "UINT64", "DOUBLE" -> 4;
            case "INT32", "UINT32", "FLOAT" -> 2;
            default -> 1;
        };
    }

    @SuppressWarnings("unchecked")
    private static <T> T invokeGetter(Object target, String methodName) {
        try {
            Method method = target.getClass().getMethod(methodName);
            return (T) method.invoke(target);
        } catch (Exception e) {
            return null;
        }
    }

    private static Object getMapValue(Map<?, ?> map, String key1, String key2) {
        Object value = map.get(key1);
        if (value == null) {
            value = map.get(key2);
        }
        return value;
    }

    private static Object getMapValue(Map<?, ?> map, String key1, String key2, String key3) {
        Object value = map.get(key1);
        if (value == null) {
            value = map.get(key2);
        }
        if (value == null) {
            value = map.get(key3);
        }
        return value;
    }
}
