package me.leelee.category.controller;

import jakarta.validation.Valid;
import me.leelee.category.common.dto.ApiResponse;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryResult;
import me.leelee.category.dto.CategoryUpdateRequest;
import me.leelee.category.service.CategoryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.PatchMapping;

import java.util.List;

@RestController
@RequestMapping("/categories")
public class CategoryController {
    
    private final CategoryService categoryService;
    
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CategoryResult> createCategory(@Valid @RequestBody CategoryCreateRequest request) {
        CategoryResult created = categoryService.createCategory(request);
        return ApiResponse.success(created);
    }

    @GetMapping
    public ApiResponse<List<CategoryResult>> getAllCategories() {
        List<CategoryResult> categories = categoryService.getAllCategories();
        return ApiResponse.success(categories);
    }

    @GetMapping("/{id}")
    public ApiResponse<CategoryResult> getCategoryById(@PathVariable Long id) {
        CategoryResult category = categoryService.getCategoryWithChildren(id);
        return ApiResponse.success(category);
    }

    @PatchMapping("/{id}")
    public ApiResponse<CategoryResult> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryUpdateRequest request
    ) {

        CategoryResult result = categoryService.updateCategory(id, request);
        return ApiResponse.success(result);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ApiResponse.noContent();
    }
}