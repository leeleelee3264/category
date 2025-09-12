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
        public DuplicateName(String message) {
            super(message);
        }
    }

    // 순환 참조
    public static class CircularReference extends GlobalException.BadRequestException  {
        public CircularReference(Long categoryId, Long parentId) {
            super(String.format("순환 참조가 발생합니다: 카테고리 %d -> 부모 %d",
                    categoryId, parentId));
        }
        
        public CircularReference(String message) {
            super(message);
        }
    }
}