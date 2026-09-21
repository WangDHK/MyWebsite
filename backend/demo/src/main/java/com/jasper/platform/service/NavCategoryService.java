package com.jasper.platform.service;

import com.jasper.platform.dto.NavCategoryItemResponse;
import com.jasper.platform.dto.NavCategoryWriteRequest;
import com.jasper.platform.entity.NavCategory;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.NavCategoryRepository;
import com.jasper.platform.repository.NavigationRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NavCategoryService {

    private final NavCategoryRepository navCategoryRepository;
    private final NavigationRepository navigationRepository;

    public NavCategoryService(
            NavCategoryRepository navCategoryRepository,
            NavigationRepository navigationRepository
    ) {
        this.navCategoryRepository = navCategoryRepository;
        this.navigationRepository = navigationRepository;
    }

    @Transactional(readOnly = true)
    public List<NavCategoryItemResponse> listActiveCategories() {
        return navCategoryRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public NavCategoryItemResponse getActiveCategory(Long id) {
        return toResponse(findActiveCategory(id));
    }

    @Transactional
    public NavCategoryItemResponse createCategory(NavCategoryWriteRequest request) {
        NavCategory category = new NavCategory();
        category.setName(request.name().trim());
        category.setSort(request.sort());
        category.setStatus(PublishStatus.ACTIVE);
        return toResponse(navCategoryRepository.save(category));
    }

    @Transactional
    public NavCategoryItemResponse updateCategory(Long id, NavCategoryWriteRequest request) {
        NavCategory category = findActiveCategory(id);
        category.setName(request.name().trim());
        category.setSort(request.sort());
        return toResponse(navCategoryRepository.save(category));
    }

    @Transactional
    public void softDeleteCategory(Long id) {
        NavCategory category = findActiveCategory(id);
        long activeLinkCount = navigationRepository.countByCategory_IdAndStatus(id, PublishStatus.ACTIVE);
        if (activeLinkCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category still has active links; move or soft-delete them first"
            );
        }
        category.setStatus(PublishStatus.INACTIVE);
        navCategoryRepository.save(category);
    }

    @Transactional(readOnly = true)
    public List<NavCategoryItemResponse> listInactiveCategories() {
        return navCategoryRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.INACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public NavCategoryItemResponse restoreCategory(Long id) {
        NavCategory category = navCategoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        if (category.getStatus() != PublishStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category is not in trash");
        }
        category.setStatus(PublishStatus.ACTIVE);
        return toResponse(navCategoryRepository.save(category));
    }

    private NavCategory findActiveCategory(Long id) {
        NavCategory category = navCategoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        if (category.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found");
        }
        return category;
    }

    private NavCategoryItemResponse toResponse(NavCategory category) {
        return new NavCategoryItemResponse(
                category.getId(),
                category.getName(),
                category.getSort(),
                category.getStatus()
        );
    }
}
