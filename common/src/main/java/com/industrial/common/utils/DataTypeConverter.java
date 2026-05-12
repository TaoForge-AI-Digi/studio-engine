package com.industrial.common.utils;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.math.BigInteger;
import java.util.HexFormat;

/**
 * 统一的数据类型转换工具类
 * 支持 Modbus TCP/RTU、TCP 等协议的数据类型转换
 * 支持多种字节序：Big Endian, Little Endian, ABCD, BADC, CDAB, DCBA
 */
public class DataTypeConverter {

    private DataTypeConverter() {}

    // ========== 字节序处理 ==========

    /**
     * 将字节序字符串转换为 Java ByteOrder
     */
    public static ByteOrder parseByteOrder(String byteOrder) {
        if (byteOrder == null) {
            return ByteOrder.BIG_ENDIAN;
        }
        return switch (byteOrder.toUpperCase()) {
            case "LITTLE_ENDIAN", "LITTLE", "DCBA" -> ByteOrder.LITTLE_ENDIAN;
            default -> ByteOrder.BIG_ENDIAN;
        };
    }

    /**
     * 创建指定字节序的 ByteBuffer
     */
    public static ByteBuffer createBuffer(int capacity, String byteOrder) {
        ByteBuffer buffer = ByteBuffer.allocate(capacity);
        buffer.order(parseByteOrder(byteOrder));
        return buffer;
    }

    /**
     * 交换寄存器中的字节顺序
     * 用于处理 ABCD, BADC, CDAB 等字节序
     */
    public static short[] swapRegisterBytes(short[] registers, String byteOrder) {
        if (registers == null || registers.length == 0) {
            return registers;
        }
        if (byteOrder == null) {
            return registers;
        }

        String upperOrder = byteOrder.toUpperCase();
        if ("ABCD".equals(upperOrder) || "BIG_ENDIAN".equals(upperOrder)) {
            return registers;
        }

        short[] result = new short[registers.length];
        for (int i = 0; i < registers.length; i++) {
            int high = (registers[i] >> 8) & 0xFF;
            int low = registers[i] & 0xFF;
            switch (upperOrder) {
                case "DCBA", "LITTLE_ENDIAN", "LITTLE" -> result[i] = (short) ((low << 8) | high);
                case "BADC" -> result[i] = registers[i];
                case "CDAB" -> result[i] = registers[i];
                default -> result[i] = registers[i];
            }
        }
        return result;
    }

    // ========== 读取时的字节序处理 ==========

    /**
     * 交换字节数组中的字节对
     * 例如: ABCD -> DCBA, BADC -> ADBC
     */
    public static byte[] swapBytePairs(byte[] data, String byteOrder) {
        if (data == null || data.length < 2) {
            return data;
        }
        if (byteOrder == null) {
            return data;
        }

        String upperOrder = byteOrder.toUpperCase();
        if ("ABCD".equals(upperOrder) || "BIG_ENDIAN".equals(upperOrder)) {
            return data;
        }

        byte[] result = new byte[data.length];
        switch (upperOrder) {
            case "DCBA", "LITTLE_ENDIAN", "LITTLE" -> {
                for (int i = 0; i < data.length; i++) {
                    result[i] = data[data.length - 1 - i];
                }
            }
            case "BADC" -> {
                for (int i = 0; i < data.length / 2; i++) {
                    result[i * 2] = data[i * 2 + 1];
                    result[i * 2 + 1] = data[i * 2];
                }
            }
            case "CDAB" -> {
                for (int i = 0; i < data.length / 4; i++) {
                    System.arraycopy(data, i * 4 + 2, result, i * 4, 2);
                    System.arraycopy(data, i * 4, result, i * 4 + 2, 2);
                }
            }
            default -> System.arraycopy(data, 0, result, 0, data.length);
        }
        return result;
    }

    // ========== 字符串转换 ==========

    /**
     * 将字节数组解码为字符串
     */
    public static String toString(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        return new String(bytes, StandardCharsets.UTF_8).stripTrailing();
    }

    /**
     * 将寄存器数组解码为字符串
     * 每个寄存器存储2个字节，高字节在前（Big Endian）
     */
    public static String decodeString(short[] registers) {
        if (registers == null || registers.length == 0) {
            return "";
        }
        byte[] bytes = new byte[registers.length * 2];
        for (int i = 0; i < registers.length; i++) {
            bytes[i * 2] = (byte) ((registers[i] >> 8) & 0xFF);
            bytes[i * 2 + 1] = (byte) (registers[i] & 0xFF);
        }
        return new String(bytes, StandardCharsets.UTF_8)
                .replaceAll("\\x00+$", "")
                .trim();
    }

    // ========== 基础类型转换 ==========

    /**
     * 根据数据类型转换时的布尔值转换
     * 数字 1 → true，其他数字 → false
     * 字符串 "1" → true，其他字符串 → Boolean.parseBoolean
     */
    public static Boolean toBooleanForDataType(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof Number num) {
            return num.intValue() == 1;
        }
        if (value instanceof String str) {
            String trimmed = str.trim();
            if ("1".equals(trimmed)) {
                return true;
            }
            if ("0".equals(trimmed)) {
                return false;
            }
            return Boolean.parseBoolean(trimmed);
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    /**
     * 转换为 16 位有符号整数
     */
    public static Short toInt16(byte[] bytes) {
        if (bytes == null || bytes.length < 2) {
            return 0;
        }
        return (short) ((bytes[0] << 8) | (bytes[1] & 0xFF));
    }

    /**
     * 转换为 32 位有符号整数
     */
    public static Integer toInt32(byte[] bytes, String byteOrder) {
        if (bytes == null || bytes.length < 4) {
            return 0;
        }
        byte[] ordered = swapBytePairs(bytes, byteOrder);
        int result = ((ordered[0] & 0xFF) << 24) | ((ordered[1] & 0xFF) << 16)
                | ((ordered[2] & 0xFF) << 8) | (ordered[3] & 0xFF);
        return result;
    }

    /**
     * 转换为 32 位有符号整数（寄存器数组）
     */
    public static Integer toInt32(short[] registers, String byteOrder) {
        if (registers == null || registers.length < 2) {
            return 0;
        }
        short[] swapped = swapRegisterBytes(registers, byteOrder);
        int result = ((swapped[0] & 0xFFFF) << 16) | (swapped[1] & 0xFFFF);
        return result;
    }

    /**
     * 转换为 32 位无符号整数
     */
    public static Long toUint32(short[] registers, String byteOrder) {
        if (registers == null || registers.length < 2) {
            return 0L;
        }
        short[] swapped = swapRegisterBytes(registers, byteOrder);
        long result = ((swapped[0] & 0xFFFF) << 16) | (swapped[1] & 0xFFFF);
        return result;
    }

    /**
     * 转换为 64 位有符号整数
     */
    public static Long toInt64(short[] registers, String byteOrder) {
        if (registers == null || registers.length < 4) {
            return 0L;
        }
        short[] swapped = swapRegisterBytes(registers, byteOrder);
        long result = ((long) (swapped[0] & 0xFFFF) << 48)
                | ((long) (swapped[1] & 0xFFFF) << 32)
                | ((long) (swapped[2] & 0xFFFF) << 16)
                | (swapped[3] & 0xFFFF);
        return result;
    }

    /**
     * 转换为 64 位无符号整数
     */
    public static BigInteger toUint64(short[] registers, String byteOrder) {
        if (registers == null || registers.length < 4) {
            return BigInteger.ZERO;
        }
        short[] swapped = swapRegisterBytes(registers, byteOrder);
        byte[] bytes = new byte[8];
        for (int i = 0; i < 4; i++) {
            bytes[i * 2] = (byte) ((swapped[i] >> 8) & 0xFF);
            bytes[i * 2 + 1] = (byte) (swapped[i] & 0xFF);
        }
        return new BigInteger(1, bytes);
    }

    /**
     * 转换为 Float（32位）
     */
    public static Float toFloat(byte[] bytes, String byteOrder) {
        if (bytes == null || bytes.length < 4) {
            return 0.0f;
        }
        byte[] ordered = swapBytePairs(bytes, byteOrder);
        int bits = ((ordered[0] & 0xFF) << 24) | ((ordered[1] & 0xFF) << 16)
                | ((ordered[2] & 0xFF) << 8) | (ordered[3] & 0xFF);
        return Float.intBitsToFloat(bits);
    }

    /**
     * 转换为 Float（寄存器数组）
     */
    public static Float toFloat(short[] registers, String byteOrder) {
        if (registers == null || registers.length < 2) {
            return 0.0f;
        }
        short[] swapped = swapRegisterBytes(registers, byteOrder);
        // 使用 & 0xFFFF 避免有符号位移问题
        int bits = ((swapped[0] & 0xFFFF) << 16) | (swapped[1] & 0xFFFF);
        return Float.intBitsToFloat(bits);
    }

    /**
     * 转换为 Double（64位）
     */
    public static Double toDouble(short[] registers, String byteOrder) {
        if (registers == null || registers.length < 4) {
            return 0.0;
        }
        short[] swapped = swapRegisterBytes(registers, byteOrder);
        // 使用 & 0xFFFF 避免有符号位移问题
        long bits = (((long) swapped[0] & 0xFFFF) << 48)
                | (((long) swapped[1] & 0xFFFF) << 32)
                | (((long) swapped[2] & 0xFFFF) << 16)
                | ((long) swapped[3] & 0xFFFF);
        return Double.longBitsToDouble(bits);
    }

    // ========== 通用转换方法 ==========

    /**
     * 将对象转换为 Number
     */
    public static Number toNumber(Object value) {
        if (value instanceof Number num) {
            return num;
        }
        if (value instanceof String str) {
            str = str.trim();
            if (str.isEmpty()) {
                return 0;
            }
            if (str.contains(".")) {
                return Double.parseDouble(str);
            } else {
                return Long.parseLong(str);
            }
        }
        throw new IllegalArgumentException("Cannot convert " +
                (value == null ? "null" : value.getClass().getName()) + " to number");
    }

    /**
     * 根据数据类型进行转换（读取结果）
     */
    public static Object convertByDataType(Object rawResult, String dataType, String byteOrder) {
        if (rawResult == null || dataType == null) {
            return rawResult;
        }

        String upperDataType = dataType.toUpperCase();

        if (rawResult instanceof short[] registers) {
            return switch (upperDataType) {
                case "BOOL", "BOOLEAN" -> toBooleanForDataType(registers[0]);
                case "STRING", "STR" -> decodeString(registers);
                case "FLOAT" -> toFloat(registers, byteOrder);
                case "DOUBLE" -> toDouble(registers, byteOrder);
                case "INT32" -> toInt32(registers, byteOrder);
                case "UINT32" -> toUint32(registers, byteOrder);
                case "INT64" -> toInt64(registers, byteOrder);
                case "UINT64" -> toUint64(registers, byteOrder);
                case "INT16" -> registers.length > 0 ? registers[0] : (short) 0;
                case "UINT16" -> registers.length > 0 ? (registers[0] & 0xFFFF) : 0;
                case "INT8", "BYTE" -> registers.length > 0 ? (byte) (registers[0] & 0xFF) : (byte) 0;
                case "UINT8" -> registers.length > 0 ? (short) (registers[0] & 0xFF) : (short) 0;
                default -> registers;
            };
        }

        if (rawResult instanceof byte[] bytes) {
            return switch (upperDataType) {
                case "BOOL", "BOOLEAN" -> toBooleanForDataType(bytes[0]);
                case "STRING", "STR" -> toString(bytes);
                case "FLOAT" -> toFloat(bytes, byteOrder);
                case "INT32", "UINT32" -> toInt32(bytes, byteOrder);
                case "INT16" -> toInt16(bytes);
                default -> bytes;
            };
        }

        if (rawResult instanceof Number num) {
            return switch (upperDataType) {
                case "BOOL", "BOOLEAN" -> toBooleanForDataType(num);
                case "INT16" -> num.shortValue();
                case "UINT16" -> num.intValue();
                case "INT32" -> num.intValue();
                case "UINT32" -> num.longValue();
                case "INT64" -> num.longValue();
                case "UINT64" -> BigInteger.valueOf(num.longValue());
                case "FLOAT" -> num.floatValue();
                case "DOUBLE" -> num.doubleValue();
                case "INT8", "BYTE" -> num.byteValue();
                case "UINT8" -> (short) (num.intValue() & 0xFF);
                default -> num;
            };
        }

        return rawResult;
    }

    // ========== 编码写入方法 ==========

    /**
     * 获取数据类型对应的寄存器数量
     */
    public static int getRegisterCount(String dataType) {
        if (dataType == null) {
            return 1;
        }
        return switch (dataType.toUpperCase()) {
            case "INT16", "UINT16", "BOOL", "INT8", "UINT8", "BYTE" -> 1;
            case "INT32", "UINT32", "FLOAT" -> 2;
            case "INT64", "UINT64", "DOUBLE" -> 4;
            default -> 1;
        };
    }

    /**
     * 将值编码为寄存器数组（用于写入）
     */
    public static short[] encodeToRegisters(Object value, String dataType, String byteOrder) {
        if (value == null) {
            return new short[0];
        }

        String upperDataType = dataType != null ? dataType.toUpperCase() : "INT16";

        boolean isStringType = "STRING".equals(upperDataType) || "STR".equals(upperDataType);

        int byteCount;
        if (isStringType) {
            byteCount = value.toString().getBytes(StandardCharsets.UTF_8).length;
        } else {
            Number numericValue = toNumber(value);
            byteCount = getRegisterCount(upperDataType) * 2;
        }

        ByteBuffer buffer = ByteBuffer.allocate(byteCount);
        buffer.order(parseByteOrder(byteOrder));

        if (isStringType) {
            byte[] bytes = value.toString().getBytes(StandardCharsets.UTF_8);
            buffer.put(bytes);
        } else {
            Number numericValue = toNumber(value);
            switch (upperDataType) {
                case "INT16", "BOOL" -> buffer.putShort(numericValue.shortValue());
                case "UINT16" -> buffer.putShort((short) numericValue.intValue());
                case "INT32", "UINT32" -> buffer.putInt(numericValue.intValue());
                case "INT64", "UINT64" -> buffer.putLong(numericValue.longValue());
                case "FLOAT" -> buffer.putFloat(numericValue.floatValue());
                case "DOUBLE" -> buffer.putDouble(numericValue.doubleValue());
                default -> buffer.putShort(numericValue.shortValue());
            }
        }

        buffer.flip();
        byte[] rawBytes = new byte[buffer.remaining()];
        buffer.get(rawBytes);

        if (isStringType) {
            return bytesToRegisters(rawBytes, byteOrder, false);
        }

        return bytesToRegisters(rawBytes, byteOrder, true);
    }

    /**
     * 将字节数组转换为寄存器数组
     */
    private static short[] bytesToRegisters(byte[] bytes, String byteOrder, boolean swapPairs) {
        if (bytes == null || bytes.length == 0) {
            return new short[0];
        }

        byte[] orderedBytes = swapPairs ? swapBytePairs(bytes, byteOrder) : bytes;

        int targetLength = (orderedBytes.length + 1) / 2;
        short[] registers = new short[targetLength];

        for (int i = 0; i < targetLength; i++) {
            int high = i * 2 < orderedBytes.length ? orderedBytes[i * 2] & 0xFF : 0;
            int low = i * 2 + 1 < orderedBytes.length ? orderedBytes[i * 2 + 1] & 0xFF : 0;
            registers[i] = (short) ((high << 8) | low);
        }

        return registers;
    }

    // ========== 缩放和偏移量处理 ==========

    /**
     * 应用缩放因子
     */
    public static Object applyScale(Object value, double scale) {
        if (value == null || scale == 1.0) {
            return value;
        }

        if (value instanceof Number num) {
            double scaled = num.doubleValue() * scale;
            if (value instanceof Float) {
                return (float) scaled;
            }
            if (value instanceof Double) {
                return scaled;
            }
            if (value instanceof Long) {
                return (long) scaled;
            }
            if (value instanceof Integer) {
                return (int) scaled;
            }
            if (value instanceof Short) {
                return (short) scaled;
            }
            if (value instanceof Byte) {
                return (byte) scaled;
            }
            return scaled;
        }
        return value;
    }

    /**
     * 应用偏移量
     */
    public static Object applyOffset(Object value, int offset) {
        if (value == null || offset == 0) {
            return value;
        }

        if (value instanceof Number num) {
            return num.doubleValue() + offset;
        }
        return value;
    }

    // ========== BCD 码转换（电力/仪表行业常用）==========

    /**
     * 将 BCD 码字节数组转换为十进制数字
     * BCD 码格式: 每个字节存储两个十进制数字 (0-9)
     */
    public static String fromBcd(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            int high = (b >> 4) & 0x0F;
            int low = b & 0x0F;
            if (high > 9 || low > 9) {
                throw new IllegalArgumentException("Invalid BCD value");
            }
            sb.append(high).append(low);
        }
        return sb.toString();
    }

    /**
     * 将十进制数字转换为 BCD 码字节数组
     */
    public static byte[] toBcd(String decimal) {
        if (decimal == null || decimal.isEmpty()) {
            return new byte[0];
        }
        if (!decimal.matches("\\d+")) {
            throw new IllegalArgumentException("Input must be decimal string");
        }

        if (decimal.length() % 2 != 0) {
            decimal = "0" + decimal;
        }

        byte[] result = new byte[decimal.length() / 2];
        for (int i = 0; i < result.length; i++) {
            int digit1 = decimal.charAt(i * 2) - '0';
            int digit2 = decimal.charAt(i * 2 + 1) - '0';
            result[i] = (byte) ((digit1 << 4) | digit2);
        }
        return result;
    }

    // ========== 十六进制/十进制字符串互转 ==========

    /**
     * 字节数组转十六进制字符串
     */
    public static String toHex(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        return HexFormat.of().formatHex(bytes);
    }

    /**
     * 十六进制字符串转字节数组
     */
    public static byte[] fromHex(String hex) {
        if (hex == null || hex.isEmpty()) {
            return new byte[0];
        }
        hex = hex.replaceAll("\\s+", "");
        if (hex.length() % 2 != 0) {
            throw new IllegalArgumentException("Hex string must have even length");
        }
        return HexFormat.of().parseHex(hex);
    }
}
