package com.industrial.device.protocol;

import com.fazecast.jSerialComm.SerialPort;
import com.industrial.device.entity.DeviceTtl;
import lombok.extern.slf4j.Slf4j;

/**
 * TTL串口协议处理器
 */
@Slf4j
public class TtlHandler implements ProtocolHandler {

    private String portName;
    private int baudRate;
    private int dataBits;
    private int stopBits;
    private String parity;
    private int timeoutMs;

    private SerialPort serialPort;

    public TtlHandler(DeviceTtl.TtlConnection config) {
        this.portName = config.getPortName();
        this.baudRate = config.getBaudRate() != null ? config.getBaudRate() : 9600;
        this.dataBits = config.getDataBits() != null ? config.getDataBits() : 8;
        this.stopBits = config.getStopBits() != null ? config.getStopBits() : 1;
        this.parity = config.getParity() != null ? config.getParity() : "none";
        this.timeoutMs = config.getTimeoutMs() != null ? config.getTimeoutMs() : 1000;
    }

    @Override
    public boolean connect() {
        try {
            closeQuietly();
            serialPort = SerialPort.getCommPort(portName);
            serialPort.setBaudRate(baudRate);
            serialPort.setNumDataBits(dataBits);
            
            int serialStopBits = switch (stopBits) {
                case 1 -> SerialPort.ONE_STOP_BIT;
                case 2 -> SerialPort.TWO_STOP_BITS;
                default -> SerialPort.ONE_STOP_BIT;
            };
            serialPort.setNumStopBits(serialStopBits);
            
            int serialParity = switch (parity.toUpperCase()) {
                case "EVEN" -> SerialPort.EVEN_PARITY;
                case "ODD" -> SerialPort.ODD_PARITY;
                default -> SerialPort.NO_PARITY;
            };
            serialPort.setParity(serialParity);
            
            serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, timeoutMs, 0);
            
            if (!serialPort.openPort()) {
                log.error("TTL连接失败: 无法打开端口 {}", portName);
                return false;
            }
            
            log.info("TTL已连接: port={}, baud={}", portName, baudRate);
            return true;
        } catch (Exception e) {
            log.error("TTL连接失败: {} - {}", portName, e.getMessage());
            return false;
        }
    }

    @Override
    public void disconnect() {
        closeQuietly();
        log.info("TTL已断开: port={}", portName);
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
        return read(address, null, dataType);
    }

    @Override
    public Object read(String address, String param, String dataType) {
        if (!isConnected()) {
            if (!connect()) {
                throw new RuntimeException("Failed to connect to TTL device: " + portName);
            }
        }

        try {
            if (address != null && !address.isEmpty()) {
                String request = address + "\n";
                serialPort.writeBytes(request.getBytes(), request.length());
            }

            if ("FIXED".equals(dataType)) {
                int fixedLength = 0;
                if (param != null && !param.isEmpty()) {
                    fixedLength = Integer.parseInt(param);
                }
                return readFixedLength(fixedLength);
            } else if ("DELIMITER".equals(dataType)) {
                return readUntilDelimiter(param != null ? param : "\r\n");
            } else {
                return readUntilDelimiter("\n");
            }
        } catch (Exception e) {
            log.error("TTL读取失败", e);
            throw new RuntimeException("TTL read failed: " + e.getMessage());
        }
    }

    private String readFixedLength(int fixedLength) {
        byte[] buffer = new byte[fixedLength];
        int bytesRead = serialPort.readBytes(buffer, fixedLength);
        if (bytesRead > 0) {
            String response = new String(buffer, 0, Math.min(bytesRead, fixedLength));
            log.debug("TTL固定长度读取响应: {}", response);
            return response;
        }
        return null;
    }

    private String readUntilDelimiter(String delimiter) {
        byte[] delimBytes = delimiter.getBytes();
        byte[] buffer = new byte[4096];
        int totalRead = 0;
        int delimIndex = 0;

        while (totalRead < buffer.length) {
            int bytesRead = serialPort.readBytes(buffer, totalRead, 1);
            if (bytesRead <= 0) {
                break;
            }

            if (buffer[totalRead] == delimBytes[delimIndex]) {
                delimIndex++;
                if (delimIndex == delimBytes.length) {
                    totalRead -= delimBytes.length - 1;
                    break;
                }
            } else {
                delimIndex = 0;
                if (buffer[totalRead] == delimBytes[0]) {
                    delimIndex = 1;
                }
            }
            totalRead++;
        }

        String response = new String(buffer, 0, totalRead);
        log.debug("TTL分隔符读取响应: {}", response);
        return response;
    }

    @Override
    public boolean write(String address, Object value, String dataType) {
        if (!isConnected()) {
            if (!connect()) {
                throw new RuntimeException("Failed to connect to TTL device");
            }
        }

        String request = address + "=" + value + "\n";
        serialPort.writeBytes(request.getBytes(), request.length());
        log.info("TTL写入: {}", request);
        return true;
    }

    @Override
    public String getProtocolType() {
        return "ttl";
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
