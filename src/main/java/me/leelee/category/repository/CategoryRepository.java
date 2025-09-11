package me.leelee.category.repository;

import me.leelee.category.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    
    // 같은 부모 아래 동일한 이름 체크 (parentId가 null이면 루트 카테고리들끼리 체크)
    boolean existsByNameAndParentId(String name, Long parentId);
}