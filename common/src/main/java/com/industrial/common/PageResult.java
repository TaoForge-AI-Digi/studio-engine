package com.industrial.common;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分页结果
 */
@Data
public class PageResult<T> implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /** 数据列表 */
    private List<T> list;
    
    /** 总记录数 */
    private long total;
    
    /** 当前页码 */
    private int pageNum;
    
    /** 每页大小 */
    private int pageSize;
    
    /** 总页数 */
    private int pages;
    
    /** 上一页 */
    private int prePage;
    
    /** 下一页 */
    private int nextPage;
    
    /** 是否有上一页 */
    private boolean hasPrePage;
    
    /** 是否有下一页 */
    private boolean hasNextPage;
    
    public PageResult() {
    }
    
    public PageResult(List<T> list, long total, int pageNum, int pageSize) {
        this.list = list;
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.pages = (int) ((total + pageSize - 1) / pageSize);
        this.prePage = pageNum > 1 ? pageNum - 1 : 1;
        this.nextPage = pageNum < pages ? pageNum + 1 : pages;
        this.hasPrePage = pageNum > 1;
        this.hasNextPage = pageNum < pages;
    }
    
    public static <T> PageResult<T> of(List<T> list, long total, int pageNum, int pageSize) {
        return new PageResult<>(list, total, pageNum, pageSize);
    }
    
    public static <T> PageResult<T> empty(int pageNum, int pageSize) {
        return new PageResult<>(List.of(), 0, pageNum, pageSize);
    }
    
    /**
     * 判断是否为空
     */
    public boolean isEmpty() {
        return list == null || list.isEmpty();
    }
    
    /**
     * 判断是否有数据
     */
    public boolean hasData() {
        return !isEmpty();
    }
}
