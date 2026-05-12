package com.industrial.device.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 连接测试结果DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionTestResultDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Boolean success;
    private String message;
    private Long responseTime;
    private String errorCode;
    private String errorDetail;
}
