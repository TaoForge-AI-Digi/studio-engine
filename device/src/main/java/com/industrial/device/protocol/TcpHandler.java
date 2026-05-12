package com.industrial.device.protocol;

import com.industrial.device.entity.DeviceTcp;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * TCP协议处理器
 */
@Slf4j
public class TcpHandler implements ProtocolHandler {

    private String ip;
    private int port;
    private int timeoutMs;
    private String encoding;
    private String byteOrder;

    private Socket socket;
    private DataInputStream inputStream;
    private DataOutputStream outputStream;

    public TcpHandler(DeviceTcp.TcpConnection config) {
        this.ip = config.getIp();
        this.port = config.getPort();
        this.timeoutMs = config.getTimeoutMs() != null ? config.getTimeoutMs() : 5000;
        this.encoding = config.getEncoding() != null ? config.getEncoding() : "UTF-8";
        this.byteOrder = config.getByteOrder() != null ? config.getByteOrder() : "BIG_ENDIAN";
    }

    @Override
    public boolean connect() {
        try {
            closeQuietly();
            socket = new Socket(ip, port);
            socket.setSoTimeout(timeoutMs);
            socket.setKeepAlive(true);
            
            inputStream = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            outputStream = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            
            log.info("TCP已连接: {}:{}", ip, port);
            return true;
        } catch (IOException e) {
            log.error("TCP连接失败: {}:{} - {}", ip, port, e.getMessage());
            return false;
        }
    }

    @Override
    public void disconnect() {
        closeQuietly();
        log.info("TCP已断开: {}:{}", ip, port);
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

    @Override
    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    @Override
    public Object read(String address, String dataType) {
        return read(address, null, dataType);
    }

    @Override
    public Object read(String address, String param, String dataType) {
        if (!isConnected()) {
            if (!connect()) {
                throw new RuntimeException("Failed to connect to TCP device: " + ip + ":" + port);
            }
        }

        try {
            if (address != null && !address.isEmpty()) {
                String request = address + "\n";
                outputStream.write(request.getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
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
        } catch (IOException e) {
            log.error("TCP读取失败", e);
            throw new RuntimeException("TCP read failed: " + e.getMessage());
        }
    }

    private String readFixedLength(int fixedLength) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int totalRead = 0;
        while (totalRead < fixedLength) {
            int toRead = Math.min(buffer.length, fixedLength - totalRead);
            int bytesRead = inputStream.read(buffer, 0, toRead);
            if (bytesRead == -1) break;
            baos.write(buffer, 0, bytesRead);
            totalRead += bytesRead;
        }
        String response = baos.toString(encoding);
        log.debug("TCP固定长度读取响应: {}", response);
        return response;
    }

    private String readUntilDelimiter(String delimiter) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] delimBytes = delimiter.getBytes(StandardCharsets.UTF_8);
        int delimIndex = 0;
        int maxBytes = 4096;
        int bytesRead = 0;

        while (bytesRead < maxBytes) {
            int b = inputStream.read();
            if (b == -1) break;
            baos.write(b);
            bytesRead++;

            if (b == delimBytes[delimIndex]) {
                delimIndex++;
                if (delimIndex == delimBytes.length) {
                    break;
                }
            } else {
                delimIndex = 0;
                if (b == delimBytes[0]) {
                    delimIndex = 1;
                }
            }
        }

        String response = baos.toString(encoding);
        if (response.endsWith(delimiter)) {
            response = response.substring(0, response.length() - delimiter.length());
        }
        log.debug("TCP分隔符读取响应: {}", response);
        return response;
    }

    @Override
    public boolean write(String address, Object value, String dataType) {
        if (!isConnected()) {
            if (!connect()) {
                throw new RuntimeException("Failed to connect to TCP device");
            }
        }

        try {
            String request = address + "=" + value + "\n";
            outputStream.write(request.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
            log.info("TCP写入: {}", request);
            return true;
        } catch (IOException e) {
            log.error("TCP写入失败", e);
            return false;
        }
    }

    @Override
    public String getProtocolType() {
        return "tcp";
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
