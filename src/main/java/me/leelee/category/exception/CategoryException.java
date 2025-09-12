package me.leelee.category.exception;

import me.leelee.category.common.exception.GlobalException;

public class CategoryException {

    public static class NotFound extends GlobalException.NotFoundException  {
        public NotFound(Long id) {
            super("카테고리를 찾을 수 없습니다: " + id);
        }
    }

    public static class DuplicateName extends GlobalException.BadRequestException {
        public DuplicateName(String message) {
            super(message);
        }
    }

    public static class CircularReference extends GlobalException.BadRequestException  {
        public CircularReference(String message) {
            super(message);
        }
    }

    public static class HasChildren extends GlobalException.BadRequestException {
        public HasChildren(String message) {
            super(message);
        }
    }
}