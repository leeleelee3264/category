package me.leelee.category.service;

import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryResult;
import me.leelee.category.exception.CategoryException;
import me.leelee.category.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CategoryService {
    
    private final CategoryRepository categoryRepository;
    
    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }
    
    @Transactional
    public CategoryResult createCategory(CategoryCreateRequest request) {

        Category parent = null;

        // parentId가 null이면 루트 카테고리를 생성하는 것
        if (request.parentId() != null) {
            parent = categoryRepository.findById(request.parentId())
                    .orElseThrow(() -> new CategoryException.NotFound(request.parentId()));
        }

        validateCategoryName(request.name(), request.parentId(), parent);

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

    // TODO: 지금 좀 구린 구조. 부모와 형제 이름 체크하는 함수로 쪼갤까 싶음
    private void validateCategoryName(String name, Long parentId, Category parent) {
        // 1. 부모와 동일한 이름 체크 (루트 카테고리는 부모가 없으므로 체크 불필요)
        if (parent != null && parent.getName().equals(name)) {
            throw new CategoryException.DuplicateName(String.format("부모 카테고리와 동일한 '%s' 이름의 카테고리는 생성할 수 없습니다.", name));
        }
        
        // 2. 같은 부모 아래 형제들과 중복 체크
        if (categoryRepository.existsByNameAndParentId(name, parentId)) {
            throw new CategoryException.DuplicateName(String.format("같은 부모 아래에 '%s' 이름의 카테고리가 이미 존재합니다.", name));
        }
    }
}