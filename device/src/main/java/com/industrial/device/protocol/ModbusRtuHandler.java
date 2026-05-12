package com.industrial.device.protocol;

import com.fazecast.jSerialComm.SerialPort;
import com.industrial.common.utils.DataTypeConverter;
import com.industrial.device.entity.DeviceModbusRtu;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Modbus RTU Protocol Handler
 */
@Slf4j
public class ModbusRtuHandler implements ProtocolHandler {

    private String portName;
    private int baudRate;
    private int dataBits;
    private int stopBits;
    private int parity;
    private int unitId;
    private int timeoutMs;
    private String byteOrder;
    private int retryCount;

    private SerialPort serialPort;

    public ModbusRtuHandler(DeviceModbusRtu.ModbusRtuConnection config) {
        this.portName = config.getPortName().trim();
        this.baudRate = config.getBaudRate();
        this.dataBits = config.getDataBits();
        this.stopBits = config.getStopBits();
        this.unitId = config.getUnitId();
        this.timeoutMs = config.getTimeoutMs();
        this.byteOrder = config.getByteOrder();
        this.retryCount = config.getRetryCount() != null ? config.getRetryCount() : 3;

        String parityStr = config.getParity().toUpperCase();
        switch (parityStr) {
            case "NONE" -> this.parity = SerialPort.NO_PARITY;
            case "EVEN" -> this.parity = SerialPort.EVEN_PARITY;
            case "ODD" -> this.parity = SerialPort.ODD_PARITY;
            default -> this.parity = SerialPort.NO_PARITY;
        }
    }

    @Override
    public boolean connect() {
        try {
            closeQuietly();
            serialPort = SerialPort.getCommPort(portName);
            serialPort.setBaudRate(baudRate);
            serialPort.setNumDataBits(dataBits);
            serialPort.setNumStopBits(stopBits);
            serialPort.setParity(parity);
            serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, timeoutMs, 0);

            if (!serialPort.openPort()) {
                log.error("Modbus RTU连接失败: 无法打开端口 {}", portName);
                return false;
            }

            log.info("Modbus RTU已连接: port={}, baud={}", portName, baudRate);
            return true;
        } catch (Exception e) {
            log.error("Modbus RTU连接失败: {} - {}", portName, e.getMessage());
            return false;
        }
    }

    @Override
    public void disconnect() {
        closeQuietly();
        log.info("Modbus RTU已断开: port={}", portName);
    }

    private void closeQuietly() {
        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
            serialPort = null;
        }
    }

    @Override
    public boolean isConnected() {
        return serialPort != null && serialPort.isOpen();
    }

    @Override
    public Object read(String address, String dataType) {
        Object rawResult = readRegisters(address, 1);
        if (rawResult instanceof short[] arr && arr.length > 0) {
            return arr[0];
        }
        return null;
    }

    @Override
    public Object readRegisters(String address, int registerCount) {
        if (!isConnected()) {
            if (!connect()) {
                throw new RuntimeException("Failed to connect to Modbus RTU device: " + portName);
            }
        }

        int registerAddress = parseModbusAddress(address);

        for (int attempt = 1; attempt <= retryCount; attempt++) {
            try {
                return readHoldingRegisters(registerAddress, registerCount);
            } catch (IOException e) {
                if (attempt < retryCount) {
                    disconnect();
                    connect();
                } else {
                    throw new RuntimeException("Read failed after " + retryCount + " attempts");
                }
            }
        }
        throw new RuntimeException("Read failed");
    }

    @Override
    public boolean write(String address, Object value, String dataType) {
        if (!isConnected()) {
            if (!connect()) {
                throw new RuntimeException("Failed to connect to Modbus RTU device");
            }
        }

        try {
            int registerAddress = parseModbusAddress(address);
            short[] registers = DataTypeConverter.encodeToRegisters(value, dataType, byteOrder);

            for (int attempt = 1; attempt <= retryCount; attempt++) {
                try {
                    return writeMultipleRegisters(registerAddress, registers);
                } catch (IOException e) {
                    if (attempt < retryCount) {
                        disconnect();
                        connect();
                    }
                }
            }
            return false;
        } catch (Exception e) {
            log.error("Modbus RTU写入失败", e);
            return false;
        }
    }

    private short[] readHoldingRegisters(int offset, int count) throws IOException {
        byte[] request = buildReadRequest(0x03, offset, count);
        byte[] response = sendRequest(request);

        int expectedByteCount = count * 2;
        int expectedResponseLength = 3 + expectedByteCount + 2;

        if (response.length < expectedResponseLength || (response[1] & 0xFF) != 0x03) {
            throw new IOException("Invalid response");
        }

        short[] registers = new short[count];
        for (int i = 0; i < count; i++) {
            int idx = 3 + i * 2;
            int highByte = response[idx] & 0xFF;
            int lowByte = response[idx + 1] & 0xFF;
            registers[i] = (short) ((highByte << 8) | lowByte);
        }

        return registers;
    }

    private boolean writeMultipleRegisters(int offset, short[] registers) throws IOException {
        byte[] request = buildWriteRequest(0x10, offset, registers);
        byte[] response = sendRequest(request);
        return response.length >= 3 && (response[1] & 0xFF) == 0x10;
    }

    private byte[] sendRequest(byte[] request) throws IOException {
        serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 10, 0);
        byte[] discardBuffer = new byte[1024];
        int discardedBytes;
        do {
            discardedBytes = serialPort.readBytes(discardBuffer, discardBuffer.length);
        } while (discardedBytes > 0);

        serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, this.timeoutMs, 0);

        int bytesWritten = serialPort.writeBytes(request, request.length);
        if (bytesWritten != request.length) {
            throw new IOException("Failed to write all bytes");
        }

        int MIN_RESPONSE_HEADER_LENGTH = 3;
        byte[] headerBuffer = new byte[MIN_RESPONSE_HEADER_LENGTH];
        int headerBytesRead = serialPort.readBytes(headerBuffer, MIN_RESPONSE_HEADER_LENGTH);

        if (headerBytesRead != MIN_RESPONSE_HEADER_LENGTH) {
            throw new IOException("Failed to read response header");
        }

        boolean isException = (headerBuffer[1] & 0x80) != 0;
        int expectedDataLength = isException ? 1 : 1 + (headerBuffer[2] & 0xFF);
        int totalExpectedResponseLength = MIN_RESPONSE_HEADER_LENGTH + expectedDataLength + 2;

        byte[] fullResponse = new byte[totalExpectedResponseLength];
        System.arraycopy(headerBuffer, 0, fullResponse, 0, headerBuffer.length);

        int remainingBytesToRead = totalExpectedResponseLength - MIN_RESPONSE_HEADER_LENGTH;
        serialPort.readBytes(fullResponse, MIN_RESPONSE_HEADER_LENGTH, remainingBytesToRead);

        return fullResponse;
    }

    private byte[] buildReadRequest(int functionCode, int offset, int count) {
        ByteBuffer buffer = ByteBuffer.allocate(8);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.put((byte) unitId);
        buffer.put((byte) functionCode);
        buffer.putShort((short) offset);
        buffer.putShort((short) count);

        byte[] pdu = buffer.array();
        return addCrc(pdu, pdu.length);
    }

    private byte[] buildWriteRequest(int functionCode, int offset, short[] registers) {
        int byteCount = registers.length * 2;
        ByteBuffer buffer = ByteBuffer.allocate(9 + byteCount);
        buffer.order(ByteOrder.BIG_ENDIAN);

        buffer.put((byte) unitId);
        buffer.put((byte) functionCode);
        buffer.putShort((short) offset);
        buffer.putShort((short) registers.length);
        buffer.put((byte) byteCount);
        for (short reg : registers) {
            buffer.putShort(reg);
        }

        byte[] pdu = buffer.array();
        return addCrc(pdu, pdu.length);
    }

    private byte[] addCrc(byte[] data, int len) {
        short crc = calculateCrc(data, len);
        byte[] result = new byte[len + 2];
        System.arraycopy(data, 0, result, 0, len);
        result[len] = (byte) (crc & 0xFF);
        result[len + 1] = (byte) ((crc >> 8) & 0xFF);
        return result;
    }

    private short calculateCrc(byte[] data, int len) {
        int crc = 0xFFFF;
        for (int pos = 0; pos < len; pos++) {
            crc ^= data[pos] & 0xFF;
            for (int i = 0; i < 8; i++) {
                if ((crc & 1) != 0) {
                    crc = (crc >>> 1) ^ 0xA001;
                } else {
                    crc >>>= 1;
                }
            }
        }
        return (short) (((crc & 0xFF) << 8) | ((crc >> 8) & 0xFF));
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
        return "modbus_rtu";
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
