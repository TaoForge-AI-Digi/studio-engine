package com.industrial.device.protocol;

import com.industrial.common.utils.DataTypeConverter;
import com.industrial.device.entity.DeviceModbusTcp;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Modbus TCP Protocol Handler
 */
@Slf4j
public class ModbusTcpHandler implements ProtocolHandler {

    private String ip;
    private int port;
    private int unitId;
    private int timeoutMs;
    private String byteOrder;
    private int retryCount;

    private Socket socket;
    private DataInputStream inputStream;
    private DataOutputStream outputStream;

    public ModbusTcpHandler(DeviceModbusTcp.ModbusTcpConnection config) {
        this.ip = config.getIp().trim();
        this.port = config.getPort();
        this.unitId = config.getUnitId();
        this.timeoutMs = config.getTimeoutMs();
        this.byteOrder = config.getByteOrder();
        Object retryObj = config.getRetryCount() == null ? config.getRetry() : config.getRetryCount();
        this.retryCount = retryObj instanceof Integer ? ((Integer) retryObj).intValue() : 3;
    }

    @Override
    public boolean connect() {
        try {
            closeQuietly();
            socket = new Socket(ip, port);
            socket.setSoTimeout(timeoutMs);
            socket.setKeepAlive(true);
            socket.setTcpNoDelay(true);

            inputStream = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            outputStream = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));

            log.info("Modbus TCP已连接: {}:{}", ip, port);
            return true;
        } catch (IOException e) {
            log.error("Modbus TCP连接失败: {}:{} - {}", ip, port, e.getMessage());
            return false;
        }
    }

    @Override
    public void disconnect() {
        closeQuietly();
        log.info("Modbus TCP已断开: {}:{}", ip, port);
    }

    private void closeQuietly() {
        try {
            if (inputStream != null) { inputStream.close(); inputStream = null; }
        } catch (IOException ignored) {}
        try {
            if (outputStream != null) { outputStream.close(); outputStream = null; }
        } catch (IOException ignored) {}
        try {
            if (socket != null) { socket.close(); socket = null; }
        } catch (IOException ignored) {}
    }

    /**
     * 清空输入缓冲区中可能残留的数据
     * 解决写入后读取时响应交叉的问题
     */
    private void clearInputBuffer() throws IOException {
        socket.setSoTimeout(100);
        try {
            byte[] trash = new byte[256];
            while (true) {
                try {
                    int available = inputStream.available();
                    if (available <= 0) break;
                    inputStream.read(trash, 0, Math.min(available, trash.length));
                } catch (SocketTimeoutException e) {
                    break;
                }
            }
        } finally {
            socket.setSoTimeout(timeoutMs);
        }
    }

    @Override
    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    @Override
    public Object read(String address, String dataType) {
        return readRegisters(address, 1);
    }

    @Override
    public Object readRegisters(String address, int registerCount) {
        if (!isConnected()) {
            if (!connect()) {
                throw new RuntimeException("Failed to connect to Modbus device: " + ip + ":" + port);
            }
        }

        int registerAddress = parseModbusAddress(address);

        for (int attempt = 1; attempt <= retryCount; attempt++) {
            try {
                short[] registers = readHoldingRegisters(registerAddress, registerCount);
                if (registerCount == 1) {
                    return registers[0];
                }
                return registers;
            } catch (IOException e) {
                log.warn("Modbus读取第 {}/{} 次尝试失败: {}", attempt, retryCount, e.getMessage());
                if (attempt < retryCount) {
                    disconnect();
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                    connect();
                } else {
                    throw new RuntimeException("Read failed after " + retryCount + " attempts: " + e.getMessage());
                }
            }
        }
        throw new RuntimeException("Read failed");
    }

    @Override
    public boolean write(String address, Object value, String dataType) {
        if (!isConnected()) {
            if (!connect()) {
                throw new RuntimeException("Failed to connect to Modbus device");
            }
        }

        try {
            int registerAddress = parseModbusAddress(address);
            short[] registers = DataTypeConverter.encodeToRegisters(value, dataType, byteOrder);

            log.debug("Modbus TCP写入请求: address={}, registerCount={}, dataType={}", 
                    registerAddress, registers.length, dataType);

            for (int attempt = 1; attempt <= retryCount; attempt++) {
                try {
                    boolean result = writeMultipleRegisters(registerAddress, registers);
                    if (result) {
                        log.debug("Modbus TCP写入成功: address={}", registerAddress);
                    }
                    return result;
                } catch (IOException e) {
                    log.warn("Modbus TCP写入第 {}/{} 次尝试失败: {}", attempt, retryCount, e.getMessage());
                    if (attempt < retryCount) {
                        disconnect();
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                        connect();
                    } else {
                        log.error("Modbus TCP写入所有重试次数均失败: address={}, error={}", 
                                registerAddress, e.getMessage());
                    }
                }
            }
            return false;
        } catch (Exception e) {
            log.error("Modbus TCP写入失败: address={}, error={}", address, e.getMessage(), e);
            return false;
        }
    }

    private short[] readHoldingRegisters(int offset, int count) throws IOException {
        clearInputBuffer();
        byte[] request = buildReadRequest(0x03, offset, count);
        outputStream.write(request);
        outputStream.flush();

        int expectedLength = 9 + count * 2;
        byte[] response = new byte[expectedLength];

        int totalRead = 0;
        while (totalRead < expectedLength) {
            int bytesRead = inputStream.read(response, totalRead, expectedLength - totalRead);
            if (bytesRead == -1) {
                throw new IOException("Connection closed by device");
            }
            totalRead += bytesRead;
        }

        if ((response[7] & 0xFF) != 0x03) {
            if ((response[7] & 0xFF) == 0x83) {
                throw new IOException("Modbus exception code: " + (response[8] & 0xFF));
            }
            throw new IOException("Invalid function code in response");
        }

        int byteCount = response[8] & 0xFF;
        if (byteCount != count * 2) {
            throw new IOException("Byte count mismatch");
        }

        short[] registers = new short[count];
        for (int i = 0; i < count; i++) {
            int highByte = response[9 + i * 2] & 0xFF;
            int lowByte = response[10 + i * 2] & 0xFF;
            registers[i] = (short) ((highByte << 8) | lowByte);
        }

        return registers;
    }

    private boolean writeMultipleRegisters(int offset, short[] registers) throws IOException {
        clearInputBuffer();
        
        byte[] request = buildWriteRequest(0x10, offset, registers);
        outputStream.write(request);
        outputStream.flush();

        byte[] response = new byte[8];
        int totalRead = 0;
        while (totalRead < 8) {
            int bytesRead = inputStream.read(response, totalRead, 8 - totalRead);
            if (bytesRead == -1) {
                log.error("Modbus TCP写入响应为空，连接被设备关闭: offset={}", offset);
                return false;
            }
            totalRead += bytesRead;
        }

        int funcCode = response[7] & 0xFF;
        if (funcCode == 0x10) {
            return true;
        } else if (funcCode == 0x90) {
            int exceptionCode = response[8] & 0xFF;
            log.error("Modbus TCP写入收到异常响应: offset={}, exceptionCode={} ({})", 
                    offset, exceptionCode, getModbusExceptionDescription(exceptionCode));
            return false;
        } else {
            log.error("Modbus TCP写入响应功能码错误: expected=0x10, actual=0x{}", 
                    Integer.toHexString(funcCode).toUpperCase());
            return false;
        }
    }
    
    private String getModbusExceptionDescription(int exceptionCode) {
        return switch (exceptionCode) {
            case 1 -> "非法功能码";
            case 2 -> "非法数据地址";
            case 3 -> "非法数据值";
            case 4 -> "从站设备故障";
            case 5 -> "确认";
            case 6 -> "从站设备忙";
            case 8 -> "存储奇偶性差错";
            case 10 -> "网关路径不可用";
            case 11 -> "网关目标设备响应失败";
            default -> "未知异常";
        };
    }

    private byte[] buildReadRequest(int functionCode, int offset, int count) {
        ByteBuffer buffer = ByteBuffer.allocate(12);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putShort((short) 1);
        buffer.putShort((short) 0);
        buffer.putShort((short) 6);
        buffer.put((byte) unitId);
        buffer.put((byte) functionCode);
        buffer.putShort((short) offset);
        buffer.putShort((short) count);
        return buffer.array();
    }

    private byte[] buildWriteRequest(int functionCode, int offset, short[] registers) {
        int byteCount = registers.length * 2;
        ByteBuffer buffer = ByteBuffer.allocate(13 + byteCount);
        buffer.order(ByteOrder.BIG_ENDIAN);

        buffer.putShort((short) 1);
        buffer.putShort((short) 0);
        buffer.putShort((short) (7 + byteCount));
        buffer.put((byte) unitId);
        buffer.put((byte) functionCode);
        buffer.putShort((short) offset);
        buffer.putShort((short) registers.length);
        buffer.put((byte) byteCount);
        for (short reg : registers) {
            buffer.putShort(reg);
        }

        return buffer.array();
    }

    private int parseModbusAddress(String address) {
        if (address.contains(":")) {
            String[] parts = address.split(":");
            int baseAddress = Integer.parseInt(parts[0].replaceAll("[^0-9]", ""));
            int offset = Integer.parseInt(parts[1]);
            return baseAddress + offset;
        }
        return Integer.parseInt(address.replaceAll("[^0-9]", ""));
    }

    @Override
    public String getProtocolType() {
        return "modbus_tcp";
    }

    @Override
    public String getByteOrder() {
        return byteOrder;
    }

    @Override
    public ConnectionTestResult testConnection() {
        long startTime = System.currentTimeMillis();
        try {
            boolean connected = connect();
            long responseTime = System.currentTimeMillis() - startTime;

            if (connected) {
                disconnect();
                return new ConnectionTestResult(true, "Connection successful", responseTime);
            } else {
                return new ConnectionTestResult(false, "Connection failed", responseTime);
            }
        } catch (Exception e) {
            return new ConnectionTestResult(false, "Connection error: " + e.getMessage(),
                    System.currentTimeMillis() - startTime);
        }
    }
}
