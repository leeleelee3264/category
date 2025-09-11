package me.leelee.category.domain;

import jakarta.persistence.*;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Getter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(
        name = "categories",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"name", "parent_id"}
        )
})
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;
    
    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY)
    @OrderBy("name ASC")
    private List<Category> children = new ArrayList<>();

    @Column(nullable = false)
    private Integer depth = 0;
    
    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected Category() {
    }

    public Category(String name) {
        this.name = name;
        this.depth = 0;
    }

    public void attachToParent(Category parent) {
        this.parent = parent;
        if (parent != null) {
            this.depth = parent.getDepth() + 1;
            // 양방향 관계 설정
            parent.getChildren().add(this);
        }
    }
}