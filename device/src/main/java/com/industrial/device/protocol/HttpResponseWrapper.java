package com.industrial.device.protocol;

/**
 * HTTP响应封装
 */
public record HttpResponseWrapper(int code, String body) {
    public boolean isSuccess() {
        return code >= 200 && code < 400;
    }
}
