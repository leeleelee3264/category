package me.leelee.category.service;

import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryDto;
import me.leelee.category.exception.CategoryException;
import me.leelee.category.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {
    
    private final CategoryRepository categoryRepository;
    
    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }
    
    @Transactional
    public CategoryDto createCategory(CategoryCreateRequest request) {
        // 카테고리 생성
        Category category = new Category(request.name());

        // 부모 카테고리 설정 (있는 경우)
        if (request.parentId() != null) {
            Category parent = categoryRepository.findByIdAndNotDeleted(request.parentId())
                    .orElseThrow(() -> new CategoryException.NotFound(request.parentId()));
            category.setParent(parent);
        }
        
        Category saved = categoryRepository.save(category);
        return CategoryDto.from(saved);
    }
}