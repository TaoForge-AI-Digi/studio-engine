package com.industrial.device.protocol;

import com.industrial.device.entity.DeviceHttp;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * HTTP协议处理器
 */
@Slf4j
public class HttpHandler implements ProtocolHandler {

    private String baseUrl;
    private String method;
    private int timeout;
    private String encoding;

    public HttpHandler(DeviceHttp.HttpConnection conn) {
        this.baseUrl = (conn != null && conn.getUrl() != null) ? conn.getUrl() : "";
        this.method = (conn != null && conn.getMethod() != null) ? conn.getMethod() : "GET";
        this.timeout = (conn != null && conn.getTimeoutMs() != null) ? conn.getTimeoutMs() : 30000;
        this.encoding = (conn != null && conn.getEncoding() != null) ? conn.getEncoding() : "UTF-8";
    }

    @Override
    public boolean connect() {
        return true;
    }

    @Override
    public void disconnect() {
    }

    @Override
    public boolean isConnected() {
        return true;
    }

    @Override
    public Object read(String address, String dataType) {
        String url = buildUrl(address);
        HttpResponseWrapper response = request(url, "GET", null);
        if (response.isSuccess()) {
            return response.body();
        }
        throw new RuntimeException("HTTP request failed: " + response.code());
    }

    @Override
    public boolean write(String address, Object value, String dataType) {
        String url = buildUrl(address);
        String body = value instanceof String ? (String) value : com.alibaba.fastjson.JSON.toJSONString(value);
        HttpResponseWrapper response = request(url, method, body);
        return response.isSuccess();
    }

    public HttpResponseWrapper request(String url, String httpMethod, String body) {
        HttpURLConnection connection = null;
        try {
            URL urlObj = new URL(url);
            connection = (HttpURLConnection) urlObj.openConnection();
            connection.setRequestMethod(httpMethod);
            connection.setConnectTimeout(timeout);
            connection.setReadTimeout(timeout);
            connection.setDoInput(true);

            connection.setRequestProperty("Content-Type", "application/json; charset=" + encoding);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "LowCode-Platform/1.0");

            if ("POST".equalsIgnoreCase(httpMethod) || "PUT".equalsIgnoreCase(httpMethod)) {
                if (body != null && !body.isEmpty()) {
                    connection.setDoOutput(true);
                    try (OutputStream os = connection.getOutputStream()) {
                        os.write(body.getBytes(StandardCharsets.UTF_8));
                    }
                }
            }

            int responseCode = connection.getResponseCode();
            String responseBody;

            InputStream inputStream = responseCode >= 400 ? connection.getErrorStream() : connection.getInputStream();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                responseBody = response.toString();
            }

            log.debug("HTTP请求: method={}, url={}, responseCode={}", httpMethod, url, responseCode);
            return new HttpResponseWrapper(responseCode, responseBody);

        } catch (Exception e) {
            log.error("HTTP请求失败: method={}, url={}", httpMethod, url, e);
            return new HttpResponseWrapper(-1, e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String buildUrl(String path) {
        if (path == null || path.isEmpty()) {
            return baseUrl;
        }
        if (path.startsWith("http://") || path.startsWith("https://")) {
            return path;
        }
        return baseUrl.endsWith("/") ? baseUrl + path : baseUrl + "/" + path;
    }

    @Override
    public String getProtocolType() {
        return "http";
    }

    @Override
    public ConnectionTestResult testConnection() {
        long startTime = System.currentTimeMillis();
        try {
            HttpResponseWrapper response = request(buildUrl(baseUrl), "GET", null);
            long responseTime = System.currentTimeMillis() - startTime;

            if (response.isSuccess()) {
                return new ConnectionTestResult(true, "Connection successful", responseTime);
            } else {
                return new ConnectionTestResult(false, "HTTP " + response.code(), responseTime);
            }
        } catch (Exception e) {
            return new ConnectionTestResult(false, "Connection error: " + e.getMessage(),
                    System.currentTimeMillis() - startTime);
        }
    }
}
