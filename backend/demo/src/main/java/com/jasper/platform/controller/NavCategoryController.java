package com.jasper.platform.controller;

import com.jasper.platform.dto.NavCategoryItemResponse;
import com.jasper.platform.dto.NavCategoryWriteRequest;
import com.jasper.platform.service.NavCategoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/nav-categories")
public class NavCategoryController {

    private final NavCategoryService navCategoryService;

    public NavCategoryController(NavCategoryService navCategoryService) {
        this.navCategoryService = navCategoryService;
    }

    @GetMapping
    public List<NavCategoryItemResponse> listCategories() {
        return navCategoryService.listActiveCategories();
    }

    @GetMapping("/trash")
    public List<NavCategoryItemResponse> listTrashedCategories() {
        return navCategoryService.listInactiveCategories();
    }

    @PostMapping("/{id}/restore")
    public NavCategoryItemResponse restoreCategory(@PathVariable Long id) {
        return navCategoryService.restoreCategory(id);
    }

    @GetMapping("/{id}")
    public NavCategoryItemResponse getCategory(@PathVariable Long id) {
        return navCategoryService.getActiveCategory(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NavCategoryItemResponse createCategory(@Valid @RequestBody NavCategoryWriteRequest request) {
        return navCategoryService.createCategory(request);
    }

    @PutMapping("/{id}")
    public NavCategoryItemResponse updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody NavCategoryWriteRequest request
    ) {
        return navCategoryService.updateCategory(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        navCategoryService.softDeleteCategory(id);
    }
}
