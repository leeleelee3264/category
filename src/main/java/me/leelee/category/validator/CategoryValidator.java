package me.leelee.category.validator;

import lombok.RequiredArgsConstructor;
import me.leelee.category.domain.Category;
import me.leelee.category.exception.CategoryException;
import me.leelee.category.repository.CategoryRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryValidator {

    private final CategoryRepository categoryRepository;

    public void validateNameUniqueness(String name, Long parentId, Category parent) {
        validateNameNotSameAsParent(name, parent);
        validateNameUniquenessAmongSiblings(name, parentId);
    }

    private void validateNameNotSameAsParent(String name, Category parent) {
        if (parent == null) return;

        if (parent.getName().equals(name)) {
            throw new CategoryException.DuplicateName(String.format("부모 카테고리와 동일한 '%s' 이름은 사용할 수 없습니다.", name));
        }
    }

    private void validateNameUniquenessAmongSiblings(String name, Long parentId) {
        if (categoryRepository.existsByNameAndParentId(name, parentId)) {
            throw new CategoryException.DuplicateName(String.format("동일 위치에 '%s' 카테고리가 이미 존재합니다.", name));
        }
    }
}
