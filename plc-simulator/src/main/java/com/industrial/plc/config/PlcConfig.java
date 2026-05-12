package com.industrial.plc.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "plc")
public class PlcConfig {
    
    private ServerConfig server = new ServerConfig();
    private List<RegisterConfig> registers = new ArrayList<>();
    
    @Data
    public static class ServerConfig {
        private String host = "0.0.0.0";
        private int port = 5020;
        private int maxConnections = 50;
    }
    
    @Data
    public static class RegisterConfig {
        private int address;
        private String name;
        private String type = "int";  // int, float, bool
        private Object initialValue;
        private Object minValue;
        private Object maxValue;
        private String simulation = "fixed";  // fixed, sine, random, increment, triangle, toggle
        private long interval = 1000;
        private double step = 1.0;
        private double amplitude = 1.0;
        private double offset = 0.0;
    }
}
