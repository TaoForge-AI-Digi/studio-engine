package com.industrial.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 分页请求参数
 */
@Data
public class PageRequest implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /** 默认每页大小 */
    private static final int DEFAULT_PAGE_SIZE = 10;
    
    /** 最大每页大小 */
    private static final int MAX_PAGE_SIZE = 100;
    
    /** 页码 */
    private Integer pageNum = 1;
    
    /** 每页大小 */
    private Integer pageSize = DEFAULT_PAGE_SIZE;
    
    /** 排序字段 */
    private String orderBy;
    
    /** 排序方向 */
    private String orderDirection = "asc";
    
    public PageRequest() {
    }
    
    public PageRequest(Integer pageNum, Integer pageSize) {
        this.pageNum = pageNum;
        this.pageSize = pageSize;
    }
    
    /**
     * 获取有效的页码
     */
    public int getValidPageNum() {
        if (pageNum == null || pageNum < 1) {
            return 1;
        }
        return pageNum;
    }
    
    /**
     * 获取有效的每页大小
     */
    public int getValidPageSize() {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        if (pageSize > MAX_PAGE_SIZE) {
            return MAX_PAGE_SIZE;
        }
        return pageSize;
    }
    
    /**
     * 计算起始索引
     */
    public int getOffset() {
        return (getValidPageNum() - 1) * getValidPageSize();
    }
    
    /**
     * 判断是否需要排序
     */
    public boolean hasOrder() {
        return orderBy != null && !orderBy.isEmpty();
    }
}
