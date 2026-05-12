// File: com/industrial/lowcode/protocol/MqttHandler.java

package com.industrial.device.protocol;

import com.industrial.device.entity.DeviceMqtt;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.mqttv5.client.*;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * MQTT Protocol Handler using Eclipse Paho MQTT v5 client
 */
@Slf4j
public class MqttHandler implements ProtocolHandler {
    private final DeviceMqtt.MqttConnection connection;
    private final String brokerUrl;           // MQTT代理服务器地址
    private final String clientId;            // MQTT客户端ID
    private final String username;            // 用户名
    private final String password;            // 密码
    private final int qos;                    // QoS服务质量等级
    private final int timeoutMs;    // 连接超时时间（毫秒）
    private final boolean cleanSession;       // 是否清除会话
    private final int keepAliveIntervalSec;   // 心跳保持间隔（秒）
    private final String publishTopic;        // 默认发布主题
    private final String subscribeTopic;      // 默认订阅主题
    private MqttClient client;
    private volatile boolean connected = false;
    private final ConcurrentHashMap<String, String> receivedMessages = new ConcurrentHashMap<>();

    // --- 重连配置 ---
    private static final int MAX_RECONNECTION_ATTEMPTS = 10; // 最大重连次数
    private static final long RECONNECTION_DELAY_MS = 5000;  // 重连延迟 5秒

    public MqttHandler(DeviceMqtt.MqttConnection conn) {
        this.connection = conn;
        this.brokerUrl = conn.getBrokerUrl();
        this.clientId = conn.getClientId();
        this.username = conn.getUsername();
        this.password = conn.getPassword();
        this.qos = conn.getQos() != null ? conn.getQos() : 1; // 提供默认值
        this.timeoutMs = conn.getTimeoutMs() != null ? conn.getTimeoutMs() : 30000; // 提供默认值
        this.cleanSession = conn.getCleanSession() != null ? conn.getCleanSession() : true; // 提供默认值
        this.keepAliveIntervalSec = conn.getKeepAliveIntervalSec() != null ? conn.getKeepAliveIntervalSec() : 60; // 提供默认值
        this.publishTopic = conn.getPublishTopic();
        this.subscribeTopic = conn.getSubscribeTopic();
    }


    @Override
    public boolean connect() {
        if (isConnected()) {
            log.warn("MQTT客户端已经连接，客户端ID: {}", this.clientId);
            return true;
        }

        try {
            // 1. 创建MqttClient实例
            this.client = new MqttClient(this.brokerUrl, this.clientId);

            // 2. 配置连接选项
            MqttConnectionOptions options = new MqttConnectionOptions();
            // Paho v5 使用 setCleanStart 代替 setCleanSession
            options.setCleanStart(true); // Or use a config flag if needed
            // Paho v5 的连接超时单位是秒
            options.setConnectionTimeout(this.timeoutMs/1000 );
            options.setKeepAliveInterval(this.keepAliveIntervalSec);

            // 设置用户名/密码（如果提供）
            if (this.username != null && !this.username.isEmpty()) {
                options.setUserName(this.username);
                if (this.password != null) {
                    options.setPassword(this.password.getBytes());
                }
            }

            // 设置回调以处理事件，如连接丢失、消息到达
            this.client.setCallback(new MyMqttCallback());

            // 3. 连接到Broker
            this.client.connect(options);
            this.connected = true;

            log.info("成功连接到MQTT代理服务器: {}，客户端ID: {}", this.brokerUrl, this.clientId);
            return true;

        } catch (MqttException e) {
            log.error("连接MQTT代理服务器失败: {}，客户端ID: {}", this.brokerUrl, this.clientId, e);
            this.connected = false;
            if (client != null) {
                try {
                    client.close();
                } catch (MqttException ex) {
                    log.warn("连接失败后关闭客户端时出错: {}", ex.getMessage());
                }
                client = null;
            }
            return false;
        }
    }

    @Override
    public void disconnect() {
        if (client != null && client.isConnected()) {
            try {
                client.disconnect();
            } catch (MqttException e) {
                log.warn("断开MQTT客户端连接时出错: {}", e.getMessage());
            }
        }
        if (client != null) {
            try {
                client.close();
            } catch (MqttException e) {
                log.warn("关闭MQTT客户端资源时出错: {}", e.getMessage());
            }
        }
        this.connected = false;
        this.client = null;
        log.info("已从MQTT代理服务器断开连接，客户端ID: {}", this.clientId);
    }

    @Override
    public boolean isConnected() {
        return this.connected && client != null && client.isConnected();
    }

    @Override
    public Object read(String address, String dataType) {
        // MQTT是pub/sub，read需要先订阅。
        throw new UnsupportedOperationException("MQTT read requires subscribe. Consider using subscribeAndWait or getLastMessage.");
    }

    @Override
    public boolean write(String address, Object value, String dataType) {
        if (!isConnected()) {
            log.error("无法向MQTT代理服务器发布消息。客户端 {} 未连接。", this.clientId);
            // 尝试在发布前连接
            if (!connect()) {
                log.error("重新连接尝试失败。无法发布到主题: {}", address);
                return false;
            }
        }

        try {
            String topic = address;
            String payload = value instanceof String ? (String) value : com.alibaba.fastjson.JSON.toJSONString(value);

            MqttMessage message = new MqttMessage(payload.getBytes("UTF-8"));
            message.setQos(this.qos);

            client.publish(topic, message);

            log.debug("发布消息到主题 '{}': {} (QoS: {})", topic, payload, this.qos);
            // 可选：存储最后发布的消息以供模拟用途
            receivedMessages.put(topic, payload);
            return true;

        } catch (MqttException e) {
            log.error("发布消息到主题 '{}' 失败，客户端ID {}: {}", address, this.clientId, e.getMessage());
            if (e.getReasonCode() == MqttException.REASON_CODE_CLIENT_EXCEPTION) {
                this.connected = false;
            }
            return false;
        } catch (Exception e) {
            log.error("发布消息到主题 '{}' 时发生意外错误，客户端ID {}: {}", address, this.clientId, e.getMessage());
            return false;
        }
    }

    public boolean publish(String topic, Object payload) {
        return write(topic, payload, null);
    }

    public boolean subscribe(String topic) {
        if (!isConnected()) {
            log.error("无法订阅。客户端 {} 未连接。", this.clientId);
            // 尝试在订阅前连接
            if (!connect()) {
                log.error("重新连接尝试失败。无法订阅主题: {}", topic);
                return false;
            }
        }
        try {
            client.subscribe(topic, this.qos);
            log.info("已订阅主题: {}，客户端ID: {}", topic, this.clientId);
            return true;
        } catch (MqttException e) {
            log.error("订阅主题 '{}' 失败，客户端ID {}: {}", topic, this.clientId, e.getMessage());
            return false;
        }
    }

    // 注意：这是一个简化的阻塞等待。实际应用程序通常使用回调。
    public String subscribeAndWait(String topic, long timeoutMs) {
        if (!subscribe(topic)) {
            log.warn("订阅主题 '{}' 失败，无法等待消息。", topic);
            return null;
        }

        long startTime = System.currentTimeMillis();
        String message = null;
        do {
            message = receivedMessages.get(topic);
            if (message != null) {
                break; // 消息找到
            }
            try {
                Thread.sleep(100); // 检查前短暂暂停
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.debug("subscribeAndWait 被中断，主题: {}", topic);
                break;
            }
        } while (System.currentTimeMillis() - startTime < timeoutMs);

        return message;
    }

    public String getLastMessage(String topic) {
        return receivedMessages.get(topic);
    }

    @Override
    public String getProtocolType() {
        return "mqtt";
    }

    @Override
    public ConnectionTestResult testConnection() {
        long startTime = System.currentTimeMillis();
        boolean success = false;
        String message = "未知错误";

        MqttClient testClient = null;
        try {
            testClient = new MqttClient(this.brokerUrl, this.clientId + "_test");

            MqttConnectionOptions options = new MqttConnectionOptions();
            options.setCleanStart(true);
            options.setConnectionTimeout(this.timeoutMs / 1000);
            options.setKeepAliveInterval(this.keepAliveIntervalSec);

            if (this.username != null && !this.username.isEmpty()) {
                options.setUserName(this.username);
                if (this.password != null) {
                    options.setPassword(this.password.getBytes());
                }
            }

            testClient.connect(options);
            success = true;
            message = "连接成功";
            testClient.disconnect();

        } catch (MqttException e) {
            message = "MQTT异常: " + e.getMessage() + " (代码: " + e.getReasonCode() + ")";
            log.debug("MQTT连接测试失败，客户端ID {}: {}", this.clientId, e.getMessage());
        } catch (Exception e) {
            message = "一般异常: " + e.getMessage();
            log.debug("MQTT连接测试期间发生一般异常，客户端ID {}: {}", this.clientId, e.getMessage());
        } finally {
            if (testClient != null) {
                try {
                    testClient.close();
                } catch (MqttException e) {
                    log.debug("关闭测试客户端时出错，客户端ID {}: {}", this.clientId, e.getMessage());
                }
            }
        }

        long responseTime = System.currentTimeMillis() - startTime;
        log.info("MQTT连接测试，客户端ID {}: 成功={}, 消息={}, 耗时={}ms", this.clientId, success, message, responseTime);
        return new ConnectionTestResult(success, message, responseTime);
    }

    // --- 重连逻辑 ---
    /**
     * 执行MQTT客户端的重连逻辑。
     * 在单独的线程中运行，避免阻塞回调线程。
     */
    private void getMqttConnected() {
        int attempts = 0;
        while (!isConnected() && attempts < MAX_RECONNECTION_ATTEMPTS) {
            attempts++;
            log.info("开始重连尝试 (尝试 {})，客户端 {}，延迟 {} 毫秒", attempts, this.clientId, RECONNECTION_DELAY_MS);

            try {
                // 等待一段时间再尝试连接
                TimeUnit.MILLISECONDS.sleep(RECONNECTION_DELAY_MS);
            } catch (InterruptedException e) {
                log.warn("客户端 {} 的重连线程被中断", this.clientId);
                Thread.currentThread().interrupt(); // Restore interrupted state
                return; // Exit retry loop if thread is interrupted
            }

            // 尝试连接
            boolean connectSuccess = connect();

            if (connectSuccess) {
                log.info("客户端 {} 重连成功！", this.clientId);
                break; // 成功则退出循环
            } else {
                log.warn("重连尝试 {} 失败，客户端 {}", attempts, this.clientId);
                // 继续下一次循环
            }
        }

        if (!isConnected()) {
            log.error("达到最大重连尝试次数 ({}). 未能重连客户端: {}", MAX_RECONNECTION_ATTEMPTS, this.clientId);
            // 你可以在这里添加进一步的处理，例如通知上层应用层
        }
    }


    // --- 用于异步事件处理的内部回调类 ---
    private class MyMqttCallback implements MqttCallback {
        @Override
        public void disconnected(MqttDisconnectResponse disconnectResponse) {
            // v5 特定的断开连接回调
            log.warn("MQTT客户端断开连接，客户端ID {}: 原因代码 = {}, 原因 = {}",
                    MqttHandler.this.clientId, disconnectResponse.getReturnCode(),
                    disconnectResponse.getReasonString() != null ? disconnectResponse.getReasonString() : "unknown");
            MqttHandler.this.connected = false;
            // 在新线程中触发重连逻辑
            new Thread(() -> MqttHandler.this.getMqttConnected()).start();
        }

        @Override
        public void mqttErrorOccurred(MqttException exception) {
            // v5 特定的错误回调
            log.error("MQTT客户端发生错误，客户端ID {}: {}", MqttHandler.this.clientId, exception.getMessage());
            // 错误通常意味着连接丢失。如果当前已连接，则触发重连。
            if (MqttHandler.this.connected) {
                log.info("客户端 {} 连接状态下发生错误，准备重连...", MqttHandler.this.clientId);
                MqttHandler.this.connected = false; // 标记为已断开
                new Thread(() -> MqttHandler.this.getMqttConnected()).start();
            }
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) throws Exception {
            String payloadStr = new String(message.getPayload());
            log.debug("客户端 {} 收到来自主题 '{}': {}", MqttHandler.this.clientId, topic, payloadStr);
            // 在map中存储消息
            MqttHandler.this.receivedMessages.put(topic, payloadStr);
            // 在这里触发基于主题/消息的任何应用程序特定逻辑
        }

        @Override
        public void deliveryComplete(IMqttToken token) {
            // 如需要，记录传递确认信息
            // log.debug("消息传递完成，客户端ID {}: Token={}", MqttHandler.this.clientId, token);
        }


        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            // v5 特定的连接完成回调
            if(reconnect) {
                log.info("MQTT客户端重新连接成功，服务器: {}，客户端: {}", serverURI, MqttHandler.this.clientId);
            } else {
                log.info("MQTT客户端连接成功，服务器: {}，客户端: {}", serverURI, MqttHandler.this.clientId);
            }
        }

        @Override
        public void authPacketArrived(int reasonCode, MqttProperties properties) {

        }
    }

}