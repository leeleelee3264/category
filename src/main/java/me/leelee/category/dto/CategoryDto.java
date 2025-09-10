package me.leelee.category.dto;

import lombok.Builder;
import me.leelee.category.domain.Category;

@Builder
public record CategoryDto(
        Long id,
        String name,
        Long parentId,
        Integer depth
){

    public static CategoryDto from(Category category) {
        return CategoryDto.builder()
                .id(category.getId())
                .name(category.getName())
                .parentId(category.getParent() != null ? category.getParent().getId() : null)
                .depth(category.getDepth())
                .build();
    }
}

