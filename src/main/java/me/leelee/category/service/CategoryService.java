package me.leelee.category.service;

import lombok.RequiredArgsConstructor;
import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryResult;
import me.leelee.category.dto.CategoryUpdateRequest;
import me.leelee.category.exception.CategoryException;
import me.leelee.category.repository.CategoryRepository;
import me.leelee.category.validator.CategoryValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {
    
    private final CategoryRepository categoryRepository;
    private final CategoryValidator categoryValidator;

    @Transactional
    public CategoryResult createCategory(CategoryCreateRequest request) {

        Category parent = request.parentId() == null ? null
            : categoryRepository.findById(request.parentId())
                .orElseThrow(() -> new CategoryException.NotFound(request.parentId()));

        categoryValidator.validateName(request.name(), request.parentId(), parent);

        Category category = new Category(request.name());
        category.attachToParent(parent);

        Category saved = categoryRepository.save(category);
        return CategoryResult.from(saved);
    }

    public List<CategoryResult> getAllCategories() {
        List<Category> allCategories = categoryRepository.findAllWithChildren();

        return allCategories.stream()
                .filter(category -> category.getParent() == null)
                .map(CategoryResult::from)
                .toList();
    }

    public CategoryResult getCategoryWithChildren(Long id) {
        Category category = categoryRepository.findByIdWithChildren(id)
                .orElseThrow(() -> new CategoryException.NotFound(id));
        return CategoryResult.from(category);
    }


    @Transactional
    public CategoryResult updateCategory(Long id, CategoryUpdateRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryException.NotFound(id));

        if (request.changeParent()) {
            updateParent(category, request.parentId());
        }

        if (request.name() != null && !request.name().isBlank()) {
            updateName(category, request.name());
        }

        Category saved = categoryRepository.save(category);
        return CategoryResult.from(saved);
    }


    private void updateName(Category category, String newName) {

        if (category.getName().equals(newName)) {
            return;
        }
        
        Long currentParentId = category.getParent() != null ? category.getParent().getId() : null;
        Category currentParent = category.getParent();
        
        categoryValidator.validateName(newName, currentParentId, currentParent);
        category.updateName(newName);
    }

    private void updateParent(Category category, Long newParentId) {
        Long currentParentId = category.getParent() != null ? category.getParent().getId() : null;
        
        if (Objects.equals(newParentId, currentParentId)) {
            return;
        }
        
        Category newParent = null;
        if (newParentId != null) {
            newParent = categoryRepository.findById(newParentId)
                    .orElseThrow(() -> new CategoryException.NotFound(newParentId));
        }
        
        categoryValidator.validateCircularReference(category, newParent);
        
        String categoryName = category.getName();
        categoryValidator.validateName(categoryName, newParentId, newParent);
        
        if (newParentId == null) {
            category.moveToRoot();
        } else {
            category.moveToParent(newParent);
        }
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findByIdWithChildren(id)
                .orElseThrow(() -> new CategoryException.NotFound(id));
        
        categoryValidator.validateHasNoChildren(category);
        
        category.detachFromParent();
        
        categoryRepository.delete(category);
    }

}