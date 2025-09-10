package me.leelee.category.repository;

import me.leelee.category.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    // TODO: Query를 안 쓰는 게 좋을 수 있다. -> 그렇게 복잡한 쿼리가 아님
    @Query("SELECT c FROM Category c WHERE c.deleted = false AND c.id = :id")
    Optional<Category> findByIdAndNotDeleted(@Param("id") Long id);
}