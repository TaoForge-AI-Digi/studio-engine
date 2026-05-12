package com.industrial.common;

/**
 * 协议常量配置
 * 统一管理所有协议相关的默认配置
 */
public final class ProtocolConstants {

    private ProtocolConstants() {
        throw new IllegalStateException("常量类不允许实例化");
    }

    // ==================== 通用默认 ====================
    public static final int DEFAULT_TIMEOUT_MS = 5000;
    public static final int DEFAULT_RETRY_COUNT = 3;
    public static final int DEFAULT_PORT = 8080;

    // ==================== Modbus ====================
    public static final class Modbus {
        private Modbus() {
            throw new IllegalStateException("内部常量类不允许实例化");
        }

        public static final int DEFAULT_TCP_PORT = 502;
        public static final int DEFAULT_UNIT_ID = 1;

        public static final int MIN_UNIT_ID = 1;
        public static final int MAX_UNIT_ID = 247;

        // 字节顺序常量
        public static final String BYTE_ORDER_BIG_ENDIAN = "BIG_ENDIAN";
        public static final String BYTE_ORDER_LITTLE_ENDIAN = "LITTLE_ENDIAN";

        // 数据类型常量
        public static final String DATA_TYPE_BOOL = "BOOL";
        public static final String DATA_TYPE_INT16 = "INT16";
        public static final String DATA_TYPE_INT32 = "INT32";
        public static final String DATA_TYPE_FLOAT = "FLOAT";
        public static final String DATA_TYPE_STRING = "STRING";
        public static final String DATA_TYPE_BOOLEAN = "BOOL";

        // Modbus功能码
        public static final int FC_READ_COILS = 1;
        public static final int FC_READ_DISCRETE_INPUTS = 2;
        public static final int FC_READ_HOLDING_REGISTERS = 3;
        public static final int FC_READ_INPUT_REGISTERS = 4;
        public static final int FC_WRITE_SINGLE_COIL = 5;
        public static final int FC_WRITE_SINGLE_REGISTER = 6;
        public static final int FC_WRITE_MULTIPLE_COILS = 15;
        public static final int FC_WRITE_MULTIPLE_REGISTERS = 16;
    }

    // ==================== TCP ====================
    public static final class Tcp {
        private Tcp() {
            throw new IllegalStateException("内部常量类不允许实例化");
        }

        public static final int DEFAULT_PORT = 8080;
        public static final String DEFAULT_HOST = "127.0.0.1";
        public static final String DEFAULT_ENCODING = "UTF-8";
        public static final String DEFAULT_LINE_SEPARATOR = "\n";
    }

    // ==================== MQTT ====================
    public static final class Mqtt {
        private Mqtt() {
            throw new IllegalStateException("内部常量类不允许实例化");
        }

        public static final String DEFAULT_BROKER = "tcp://localhost:1883";
        public static final int DEFAULT_QOS = 1;
    }

    // ==================== HTTP ====================
    public static final class Http {
        private Http() {
            throw new IllegalStateException("内部常量类不允许实例化");
        }

        public static final String DEFAULT_BASE_URL = "http://localhost:8080/api";
        public static final int DEFAULT_TIMEOUT = 30000;
    }

    // ==================== 串口 ====================
    public static final class Serial {
        private Serial() {
            throw new IllegalStateException("内部常量类不允许实例化");
        }

        public static final String DEFAULT_PORT = "COM1";
        public static final int DEFAULT_BAUD_RATE = 9600;
    }

    // ==================== 质量状态 ====================
    public static final class Quality {
        private Quality() {
            throw new IllegalStateException("内部常量类不允许实例化");
        }

        public static final String GOOD = "GOOD";
        public static final String BAD = "BAD";
        public static final String UNCERTAIN = "UNCERTAIN";
        public static final String INITIAL = "INITIAL";
    }
}
