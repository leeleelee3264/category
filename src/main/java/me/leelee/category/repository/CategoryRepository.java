package me.leelee.category.repository;

import me.leelee.category.domain.Category;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameAndParentId(String name, Long parentId);

    @EntityGraph(attributePaths = {"children"})
    @Query("SELECT c FROM Category c WHERE c.id = :id")
    Optional<Category> findByIdWithChildren(@Param("id") Long id);

    @EntityGraph(attributePaths = {"children"})
    @Query("SELECT c FROM Category c")
    List<Category> findAllWithChildren();
}