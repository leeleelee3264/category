package me.leelee.category.dto;

import lombok.Builder;
import me.leelee.category.domain.Category;

import java.util.List;

@Builder
public record CategoryResult(
        Long id,
        String name,
        Long parentId,
        Integer depth,
        List<CategoryResult>children
){

    public static CategoryResult from(Category category) {
        return CategoryResult.builder()
                .id(category.getId())
                .name(category.getName())
                .parentId(category.getParent() != null ? category.getParent().getId() : null)
                .depth(category.getDepth())
                .children(category.getChildren().stream().map(CategoryResult::from).toList())
                .build();
    }
}

