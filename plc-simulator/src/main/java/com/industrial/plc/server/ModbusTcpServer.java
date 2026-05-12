package com.industrial.plc.server;

import com.industrial.plc.config.PlcConfig;
import com.industrial.plc.model.PlcDataModel;
import com.industrial.plc.model.Register;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@RequiredArgsConstructor
public class ModbusTcpServer {
    
    private final PlcConfig config;
    private final PlcDataModel dataModel;
    
    private ServerSocket serverSocket;
    private final ExecutorService acceptExecutor = Executors.newSingleThreadExecutor();
    private final Map<Socket, ClientHandler> clientHandlers = new ConcurrentHashMap<>();
    private final AtomicInteger connectionCount = new AtomicInteger(0);
    private volatile boolean running = false;
    
    @PostConstruct
    public void start() {
        try {
            int port = config.getServer().getPort();
            int maxConnections = config.getServer().getMaxConnections();
            
            serverSocket = new ServerSocket(port, maxConnections);
            running = true;
            
            acceptExecutor.submit(this::acceptConnections);
            
            log.info("========================================");
            log.info("  PLC 模拟器已启动");
            log.info("  Modbus TCP: {}:{}", config.getServer().getHost(), port);
            log.info("  HTTP API: http://localhost:8888");
            log.info("========================================");
            log.info("");
            log.info("寄存器统计:");
            log.info("  - 保持寄存器: {}", dataModel.getAllHoldingRegisters().size());
            log.info("  - 输入寄存器: {}", dataModel.getAllInputRegisters().size());
            log.info("  - 线圈: {}", dataModel.getAllCoils().size());
            log.info("  - 离散输入: {}", dataModel.getAllDiscreteInputs().size());
            log.info("");
            log.info("支持的功能码:");
            log.info("  FC01 (0x01) - 读线圈");
            log.info("  FC02 (0x02) - 读离散输入");
            log.info("  FC03 (0x03) - 读保持寄存器");
            log.info("  FC04 (0x04) - 读输入寄存器");
            log.info("  FC05 (0x05) - 写单线圈");
            log.info("  FC06 (0x06) - 写单寄存器");
            log.info("  FC15 (0x0F) - 写多线圈");
            log.info("  FC16 (0x10) - 写多寄存器");
            log.info("");
            log.info("可用API端点:");
            log.info("  GET  /api/registers      - 获取所有寄存器");
            log.info("  GET  /api/registers/{id} - 获取指定寄存器");
            log.info("  PUT  /api/registers/{id} - 设置寄存器值");
            log.info("  GET  /api/status         - 获取服务器状态");
            log.info("========================================");
            
        } catch (IOException e) {
            log.error("启动Modbus TCP服务器失败: {}", e.getMessage());
            throw new RuntimeException("服务器启动失败", e);
        }
    }
    
    @PreDestroy
    public void stop() {
        running = false;
        log.info("正在停止PLC模拟器...");
        
        clientHandlers.values().forEach(ClientHandler::close);
        clientHandlers.clear();
        
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            log.error("关闭服务器套接字时出错: {}", e.getMessage());
        }
        
        acceptExecutor.shutdownNow();
        log.info("PLC模拟器已停止");
    }
    
    private void acceptConnections() {
        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                int connId = connectionCount.incrementAndGet();
                
                log.info("客户端 #{} 已连接: {}", connId, clientSocket.getRemoteSocketAddress());
                
                ClientHandler handler = new ClientHandler(clientSocket, connId);
                clientHandlers.put(clientSocket, handler);
                
                new Thread(handler).start();
                
            } catch (IOException e) {
                if (running) {
                    log.error("接受连接时出错: {}", e.getMessage());
                }
            }
        }
    }
    
    private class ClientHandler implements Runnable {
        private final Socket socket;
        private final int connectionId;
        private DataInputStream input;
        private DataOutputStream output;
        
        ClientHandler(Socket socket, int connectionId) throws IOException {
            this.socket = socket;
            this.connectionId = connectionId;
            this.input = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            this.output = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        }
        
        @Override
        public void run() {
            try {
                while (running && !socket.isClosed()) {
                    try {
                        processRequest();
                    } catch (EOFException e) {
                        log.debug("客户端 #{} 连接已关闭", connectionId);
                        break;
                    }
                }
            } catch (IOException e) {
                if (running) {
                    log.error("处理客户端 #{} 请求时出错: {}", connectionId, e.getMessage());
                }
            } finally {
                close();
            }
        }
        
        private void processRequest() throws IOException {
            // 读取Modbus TCP头 (7字节)
            byte[] header = new byte[7];
            input.readFully(header);
            
            // 解析MBAP头
            short transactionId = (short) ((header[0] << 8) | (header[1] & 0xFF));
            // short protocolId = (short) ((header[2] << 8) | (header[3] & 0xFF)); // 始终为0
            short length = (short) ((header[4] << 8) | (header[5] & 0xFF));
            byte unitId = header[6];
            
            // 读取PDU
            byte[] pdu = new byte[length - 1];
            input.readFully(pdu);
            
            byte functionCode = pdu[0];
            
            log.debug("客户端 #{} 请求: TID={}, FC={}", connectionId, transactionId & 0xFFFF, functionCode);
            
            // 处理请求
            byte[] response = handleFunctionCode(functionCode, pdu);
            
            // 发送响应
            output.write(response);
            output.flush();
            
        }
        
        private byte[] handleFunctionCode(byte functionCode, byte[] pdu) {
            return switch (functionCode) {
                case 1 -> readCoils(pdu);
                case 2 -> readDiscreteInputs(pdu);
                case 3 -> readHoldingRegisters(pdu);
                case 4 -> readInputRegisters(pdu);
                case 5 -> writeSingleCoil(pdu);
                case 6 -> writeSingleRegister(pdu);
                case 15 -> writeMultipleCoils(pdu);
                case 16 -> writeMultipleRegisters(pdu);
                default -> createExceptionResponse(functionCode, (byte) 1); // Illegal function
            };
        }
        
        // FC01: 读线圈
        private byte[] readCoils(byte[] pdu) {
            int startAddress = ((pdu[1] << 8) & 0xFF00) | (pdu[2] & 0xFF);
            int quantity = ((pdu[3] << 8) & 0xFF00) | (pdu[4] & 0xFF);
            
            if (quantity < 1 || quantity > 2000) {
                return createExceptionResponse((byte) 1, (byte) 3); // Illegal quantity
            }
            
            int byteCount = (quantity + 7) / 8;
            ByteBuffer response = ByteBuffer.allocate(9 + byteCount);
            response.order(ByteOrder.BIG_ENDIAN);
            
            // MBAP
            response.putShort((short) 1); // transaction ID
            response.putShort((short) 0); // protocol ID
            response.putShort((short) (3 + byteCount)); // length
            response.put(pdu[1]); // unit ID
            
            // PDU
            response.put((byte) 1); // function code
            response.put((byte) byteCount);
            
            // 读取线圈值
            for (int i = 0; i < byteCount; i++) {
                byte coilByte = 0;
                for (int bit = 0; bit < 8; bit++) {
                    int address = startAddress + i * 8 + bit;
                    Register coil = dataModel.getCoil(address);
                    if (coil != null && coil.getBoolValue()) {
                        coilByte |= (1 << bit);
                    }
                }
                response.put(coilByte);
            }
            
            return response.array();
        }
        
        // FC02: 读离散输入
        private byte[] readDiscreteInputs(byte[] pdu) {
            int startAddress = ((pdu[1] << 8) & 0xFF00) | (pdu[2] & 0xFF);
            int quantity = ((pdu[3] << 8) & 0xFF00) | (pdu[4] & 0xFF);
            
            if (quantity < 1 || quantity > 2000) {
                return createExceptionResponse((byte) 2, (byte) 3);
            }
            
            int byteCount = (quantity + 7) / 8;
            ByteBuffer response = ByteBuffer.allocate(9 + byteCount);
            response.order(ByteOrder.BIG_ENDIAN);
            
            response.putShort((short) 1);
            response.putShort((short) 0);
            response.putShort((short) (3 + byteCount));
            response.put(pdu[1]);
            response.put((byte) 2);
            response.put((byte) byteCount);
            
            for (int i = 0; i < byteCount; i++) {
                byte inputByte = 0;
                for (int bit = 0; bit < 8; bit++) {
                    int address = startAddress + i * 8 + bit;
                    Register input = dataModel.getDiscreteInput(address);
                    if (input != null && input.getBoolValue()) {
                        inputByte |= (1 << bit);
                    }
                }
                response.put(inputByte);
            }
            
            return response.array();
        }
        
        // FC03: 读保持寄存器
        private byte[] readHoldingRegisters(byte[] pdu) {
            int startAddress = ((pdu[1] << 8) & 0xFF00) | (pdu[2] & 0xFF);
            int quantity = ((pdu[3] << 8) & 0xFF00) | (pdu[4] & 0xFF);
            
            if (quantity < 1 || quantity > 125) {
                return createExceptionResponse((byte) 3, (byte) 3);
            }
            
            int byteCount = quantity * 2;
            ByteBuffer response = ByteBuffer.allocate(9 + byteCount);
            response.order(ByteOrder.BIG_ENDIAN);
            
            response.putShort((short) 1);
            response.putShort((short) 0);
            response.putShort((short) (3 + byteCount));
            response.put(pdu[1]);
            response.put((byte) 3);
            response.put((byte) byteCount);
            
            for (int i = 0; i < quantity; i++) {
                Register register = dataModel.getHoldingRegister(startAddress + i);
                short value = register != null ? register.getShortValue() : 0;
                response.putShort(value);
            }
            
            return response.array();
        }
        
        // FC04: 读输入寄存器
        private byte[] readInputRegisters(byte[] pdu) {
            int startAddress = ((pdu[1] << 8) & 0xFF00) | (pdu[2] & 0xFF);
            int quantity = ((pdu[3] << 8) & 0xFF00) | (pdu[4] & 0xFF);
            
            if (quantity < 1 || quantity > 125) {
                return createExceptionResponse((byte) 4, (byte) 3);
            }
            
            int byteCount = quantity * 2;
            ByteBuffer response = ByteBuffer.allocate(9 + byteCount);
            response.order(ByteOrder.BIG_ENDIAN);
            
            response.putShort((short) 1);
            response.putShort((short) 0);
            response.putShort((short) (3 + byteCount));
            response.put(pdu[1]);
            response.put((byte) 4);
            response.put((byte) byteCount);
            
            for (int i = 0; i < quantity; i++) {
                Register register = dataModel.getInputRegister(startAddress + i);
                short value = register != null ? register.getShortValue() : 0;
                response.putShort(value);
            }
            
            return response.array();
        }
        
        // FC05: 写单线圈
        private byte[] writeSingleCoil(byte[] pdu) {
            int address = ((pdu[1] << 8) & 0xFF00) | (pdu[2] & 0xFF);
            int value = ((pdu[3] << 8) & 0xFF00) | (pdu[4] & 0xFF);
            
            Register coil = dataModel.getCoil(address);
            if (coil != null) {
                coil.setValue(value == 0xFF00 ? 1 : 0);
                log.debug("写线圈 [{}] = {}", coil.getName(), value == 0xFF00);
            }
            
            ByteBuffer response = ByteBuffer.allocate(12);
            response.order(ByteOrder.BIG_ENDIAN);
            response.putShort((short) 1);
            response.putShort((short) 0);
            response.putShort((short) 6);
            response.put(pdu[1]);
            response.put((byte) 5);
            response.put(pdu[1]);
            response.put(pdu[2]);
            response.put(pdu[3]);
            response.put(pdu[4]);
            
            return response.array();
        }
        
        // FC06: 写单寄存器
        private byte[] writeSingleRegister(byte[] pdu) {
            int address = ((pdu[1] << 8) & 0xFF00) | (pdu[2] & 0xFF);
            short value = (short) (((pdu[3] << 8) & 0xFF00) | (pdu[4] & 0xFF));
            
            Register register = dataModel.getHoldingRegister(address);
            if (register != null) {
                register.setValue(value);
                log.debug("写寄存器 [{}] = {}", register.getName(), value);
            }
            
            ByteBuffer response = ByteBuffer.allocate(12);
            response.order(ByteOrder.BIG_ENDIAN);
            response.putShort((short) 1);
            response.putShort((short) 0);
            response.putShort((short) 6);
            response.put(pdu[1]);
            response.put((byte) 6);
            response.put(pdu[1]);
            response.put(pdu[2]);
            response.put(pdu[3]);
            response.put(pdu[4]);
            
            return response.array();
        }
        
        // FC15: 写多线圈
        private byte[] writeMultipleCoils(byte[] pdu) {
            int startAddress = ((pdu[1] << 8) & 0xFF00) | (pdu[2] & 0xFF);
            int quantity = ((pdu[3] << 8) & 0xFF00) | (pdu[4] & 0xFF);
            int byteCount = pdu[6];
            
            for (int i = 0; i < quantity; i++) {
                int address = startAddress + i;
                int byteIndex = i / 8;
                int bitIndex = i % 8;
                boolean value = (pdu[7 + byteIndex] & (1 << bitIndex)) != 0;
                
                Register coil = dataModel.getCoil(address);
                if (coil != null) {
                    coil.setValue(value ? 1 : 0);
                }
            }
            
            ByteBuffer response = ByteBuffer.allocate(12);
            response.order(ByteOrder.BIG_ENDIAN);
            response.putShort((short) 1);
            response.putShort((short) 0);
            response.putShort((short) 6);
            response.put(pdu[1]);
            response.put((byte) 15);
            response.put(pdu[1]);
            response.put(pdu[2]);
            response.put(pdu[3]);
            response.put(pdu[4]);
            
            return response.array();
        }
        
        // FC16: 写多寄存器
        private byte[] writeMultipleRegisters(byte[] pdu) {
            int startAddress = ((pdu[1] << 8) & 0xFF00) | (pdu[2] & 0xFF);
            int quantity = ((pdu[3] << 8) & 0xFF00) | (pdu[4] & 0xFF);
            
            for (int i = 0; i < quantity; i++) {
                int offset = 7 + i * 2;
                short value = (short) (((pdu[offset] << 8) & 0xFF00) | (pdu[offset + 1] & 0xFF));
                
                Register register = dataModel.getHoldingRegister(startAddress + i);
                if (register != null) {
                    register.setValue(value);
                }
            }
            
            ByteBuffer response = ByteBuffer.allocate(12);
            response.order(ByteOrder.BIG_ENDIAN);
            response.putShort((short) 1);
            response.putShort((short) 0);
            response.putShort((short) 6);
            response.put(pdu[1]);
            response.put((byte) 16);
            response.put(pdu[1]);
            response.put(pdu[2]);
            response.put(pdu[3]);
            response.put(pdu[4]);
            
            return response.array();
        }
        
        private byte[] createExceptionResponse(byte functionCode, byte exceptionCode) {
            ByteBuffer response = ByteBuffer.allocate(9);
            response.order(ByteOrder.BIG_ENDIAN);
            response.putShort((short) 1);
            response.putShort((short) 0);
            response.putShort((short) 3);
            response.put((byte) 1);
            response.put((byte) (functionCode | 0x80));
            response.put(exceptionCode);
            
            log.warn("Modbus异常响应: FC={}, Exception={}", functionCode, exceptionCode);
            return response.array();
        }
        
        void close() {
            try {
                clientHandlers.remove(socket);
                connectionCount.decrementAndGet();
                socket.close();
                log.info("客户端 #{} 已断开", connectionId);
            } catch (IOException e) {
                log.error("关闭客户端连接时出错: {}", e.getMessage());
            }
        }
    }
    
    public boolean isRunning() {
        return running;
    }
    
    public int getConnectionCount() {
        return connectionCount.get();
    }
}
