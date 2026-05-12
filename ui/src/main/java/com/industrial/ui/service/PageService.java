package com.industrial.ui.service;

import com.industrial.ui.entity.Page;
import com.industrial.ui.repository.PageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * 页面服务
 */
@Service
@RequiredArgsConstructor
public class PageService {

    private final PageRepository pageRepository;

    public List<Page> getAllPages(String projectId) {
        return pageRepository.findAll(projectId);
    }

    public Optional<Page> getPageById(String projectId, String id) {
        return pageRepository.findById(projectId, id);
    }

    public Page createOrUpdatePage(String projectId, Page page) {
        return pageRepository.save(projectId, page);
    }

    public void deletePage(String projectId, String id) {
        pageRepository.deleteById(projectId, id);
    }
}
