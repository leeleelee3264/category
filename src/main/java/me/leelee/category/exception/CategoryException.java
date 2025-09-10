package me.leelee.category.exception;

import me.leelee.category.common.exception.GlobalException;

public class CategoryException {

    // 카테고리를 찾을 수 없음
    public static class NotFound extends GlobalException.NotFoundException  {
        public NotFound(Long id) {
            super("카테고리를 찾을 수 없습니다: " + id);
        }
    }

    // 중복된 카테고리 이름
    public static class DuplicateName extends GlobalException.BadRequestException {
        public DuplicateName(String name, Long parentId) {
            super(String.format("같은 부모 아래에 '%s' 이름의 카테고리가 이미 존재합니다", name));
        }
    }

    // 순환 참조
    public static class CircularReference extends GlobalException.BadRequestException  {
        public CircularReference(Long categoryId, Long parentId) {
            super(String.format("순환 참조가 발생합니다: 카테고리 %d -> 부모 %d",
                    categoryId, parentId));
        }
    }
}