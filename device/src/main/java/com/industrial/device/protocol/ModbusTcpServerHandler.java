package com.industrial.device.protocol;

import com.industrial.device.entity.DeviceModbusTcpServer;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Modbus TCP服务器处理器
 */
@Slf4j
public class ModbusTcpServerHandler implements ProtocolHandler {

    private final DeviceModbusTcpServer device;
    private final DeviceModbusTcpServer.ModbusTcpServerConnection config;
    
    private ServerSocket serverSocket;
    private ExecutorService executorService;
    private volatile boolean running = false;
    
    private final Map<Integer, DeviceModbusTcpServer.ServerVariable> registerMap = new ConcurrentHashMap<>();

    public ModbusTcpServerHandler(DeviceModbusTcpServer device) {
        this.device = device;
        this.config = device.getConnection();
        
        if (device.getVariables() != null) {
            for (DeviceModbusTcpServer.ServerVariable var : device.getVariables()) {
                int address = parseAddress(var.getAddress());
                registerMap.put(address, var);
            }
        }
    }

    @Override
    public boolean connect() {
        if (running) {
            return true;
        }
        
        try {
            String ip = config.getIp() != null ? config.getIp() : "0.0.0.0";
            int port = config.getPort() != null ? config.getPort() : 502;
            int maxConnections = config.getMaxConnections() != null ? config.getMaxConnections() : 10;
            
            serverSocket = new ServerSocket(port, maxConnections);
            executorService = Executors.newFixedThreadPool(maxConnections);
            running = true;
            
            executorService.submit(this::acceptConnections);
            
            log.info("Modbus TCP服务器已启动: {}:{}", ip, port);
            return true;
        } catch (IOException e) {
            log.error("启动Modbus TCP服务器失败", e);
            return false;
        }
    }

    private void acceptConnections() {
        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                executorService.submit(() -> handleClient(clientSocket));
            } catch (IOException e) {
                if (running) {
                    log.error("接受连接时出错", e);
                }
            }
        }
    }

    private void handleClient(Socket socket) {
        try {
            log.info("客户端已连接: {}", socket.getRemoteSocketAddress());
            DataInputStream input = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            DataOutputStream output = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            
            while (running && !socket.isClosed()) {
                try {
                    byte[] header = new byte[7];
                    input.readFully(header);
                    
                    short transactionId = (short) ((header[0] << 8) | (header[1] & 0xFF));
                    short protocolId = (short) ((header[2] << 8) | (header[3] & 0xFF));
                    short length = (short) ((header[4] << 8) | (header[5] & 0xFF));
                    byte unitId = header[6];
                    
                    byte[] body = new byte[length - 1];
                    input.readFully(body);
                    
                    byte[] response = processRequest(transactionId, protocolId, unitId, body);
                    output.write(response);
                    output.flush();
                    
                } catch (IOException e) {
                    log.debug("客户端已断开连接");
                    break;
                }
            }
        } catch (Exception e) {
            log.error("处理客户端时出错", e);
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private byte[] processRequest(short transactionId, short protocolId, byte unitId, byte[] body) {
        byte functionCode = body[0];
        
        ByteBuffer response = ByteBuffer.allocate(1024);
        response.order(ByteOrder.BIG_ENDIAN);
        response.putShort(transactionId);
        response.putShort(protocolId);
        
        switch (functionCode) {
            case 3 -> { // Read Holding Registers
                short startAddress = (short) ((body[1] << 8) | (body[2] & 0xFF));
                short quantity = (short) ((body[3] << 8) | (body[4] & 0xFF));
                
                byte[] data = new byte[quantity * 2 + 3];
                data[0] = unitId;
                data[1] = functionCode;
                data[2] = (byte) (quantity * 2);
                
                for (int i = 0; i < quantity; i++) {
                    DeviceModbusTcpServer.ServerVariable var = registerMap.get(startAddress + i);
                    short value = 0;
                    if (var != null && var.getCurrentValue() instanceof Number) {
                        value = ((Number) var.getCurrentValue()).shortValue();
                    }
                    data[3 + i * 2] = (byte) (value >> 8);
                    data[3 + i * 2 + 1] = (byte) (value & 0xFF);
                }
                
                response.putShort((short) (data.length + 2));
                response.put(data);
            }
            case 6 -> { // Write Single Register
                short address = (short) ((body[1] << 8) | (body[2] & 0xFF));
                short value = (short) ((body[3] << 8) | (body[4] & 0xFF));
                
                DeviceModbusTcpServer.ServerVariable var = registerMap.get((int) address);
                if (var != null && var.getWritable()) {
                    var.setCurrentValue(value);
                    registerMap.put((int) address, var);
                }
                
                response.putShort((short) (body.length + 2));
                response.put(body);
            }
            default -> {
                byte[] data = new byte[3];
                data[0] = unitId;
                data[1] = (byte) (functionCode | 0x80);
                data[2] = 1; // Illegal function
                
                response.putShort((short) (data.length + 2));
                response.put(data);
            }
        }
        
        byte[] result = new byte[response.position()];
        response.flip();
        response.get(result);
        return result;
    }

    private int parseAddress(String address) {
        if (address == null) return 0;
        String num = address.replaceAll("[^0-9]", "");
        return num.isEmpty() ? 0 : Integer.parseInt(num);
    }

    @Override
    public void disconnect() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
            if (executorService != null) {
                executorService.shutdownNow();
            }
            log.info("Modbus TCP服务器已停止");
        } catch (IOException e) {
            log.error("停止服务器时出错", e);
        }
    }

    @Override
    public boolean isConnected() {
        return running;
    }

    @Override
    public Object read(String address, String dataType) {
        int addr = parseAddress(address);
        DeviceModbusTcpServer.ServerVariable var = registerMap.get(addr);
        return var != null ? var.getCurrentValue() : null;
    }

    @Override
    public boolean write(String address, Object value, String dataType) {
        int addr = parseAddress(address);
        DeviceModbusTcpServer.ServerVariable var = registerMap.get(addr);
        if (var != null && var.getWritable()) {
            var.setCurrentValue(value);
            registerMap.put(addr, var);
            return true;
        }
        return false;
    }

    @Override
    public String getProtocolType() {
        return "modbus_tcp_server";
    }

    @Override
    public ConnectionTestResult testConnection() {
        long startTime = System.currentTimeMillis();
        try {
            boolean started = connect();
            long responseTime = System.currentTimeMillis() - startTime;
            
            if (started) {
                disconnect();
                return new ConnectionTestResult(true, "Server started successfully", responseTime);
            } else {
                return new ConnectionTestResult(false, "Failed to start server", responseTime);
            }
        } catch (Exception e) {
            return new ConnectionTestResult(false, "Server error: " + e.getMessage(),
                    System.currentTimeMillis() - startTime);
        }
    }
}
