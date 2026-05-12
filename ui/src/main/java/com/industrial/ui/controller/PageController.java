package com.industrial.ui.controller;

import com.industrial.common.AjaxResult; // 确保导入了 AjaxResult
import com.industrial.ui.entity.Page;
import com.industrial.ui.service.PageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 页面控制器
 */
@RestController
@RequestMapping("/pages/{projectId}")
@RequiredArgsConstructor
public class PageController {

    private final PageService pageService;

    @GetMapping("/getList")
    public AjaxResult<List<Page>> getAllPages(@PathVariable String projectId) {
        List<Page> pages = pageService.getAllPages(projectId);
        return AjaxResult.success("获取页面列表成功", pages); // 或者只返回数据 AjaxResult.success(pages);
    }

    @GetMapping("/{id}")
    public AjaxResult<Page> getPage(@PathVariable String projectId, @PathVariable String id) {
        return pageService.getPageById(projectId, id)
                .map(page -> AjaxResult.success("获取页面成功", page)) // 如果找到了，返回成功和页面数据
                .orElse(AjaxResult.error("页面不存在")); // 如果没找到，返回错误信息
        // 或者也可以返回 AjaxResult.success(null)，取决于业务需求
    }

    @PostMapping("/save")
    public AjaxResult<Page> savePage(@PathVariable String projectId, @RequestBody Page page) {
        Page savedPage = pageService.createOrUpdatePage(projectId, page);
        return AjaxResult.success("页面保存成功", savedPage); // 或者 AjaxResult.success(savedPage);
    }

    @DeleteMapping("/{id}")
    public AjaxResult<Void> deletePage(@PathVariable String projectId, @PathVariable String id) {
        pageService.deletePage(projectId, id);
        return AjaxResult.success("页面删除成功"); // 删除操作通常不需要返回具体数据，所以泛型是 Void
    }
}