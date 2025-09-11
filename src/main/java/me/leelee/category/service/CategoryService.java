package me.leelee.category.service;

import lombok.RequiredArgsConstructor;
import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryResult;
import me.leelee.category.exception.CategoryException;
import me.leelee.category.repository.CategoryRepository;
import me.leelee.category.validator.CategoryValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

        categoryValidator.validateNameUniqueness(request.name(), request.parentId(), parent);

        Category category = new Category(request.name());
        if (parent != null) {
            category.attachToParent(parent);
        }
        
        Category saved = categoryRepository.save(category);
        return CategoryResult.from(saved);
    }

    public List<CategoryResult> getAllCategories() {
        List<Category> allCategories = categoryRepository.findAll();

        return allCategories.stream()
                .filter(category -> category.getParent() == null)
                .map(CategoryResult::from)
                .toList();
    }

    public CategoryResult getCategoryWithChildren(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryException.NotFound(id));
        return CategoryResult.from(category);
    }

}