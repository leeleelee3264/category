package me.leelee.category.domain;

import jakarta.persistence.*;
import lombok.Setter;
import org.hibernate.annotations.SQLDelete;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// TODO: 부모자식 연관관계 점검 -> 지금 어느 쪽에서 추가를 할 수 있는지. (1) 부모에서 자식을, (2) 자식에서 부모를. 어떤 게 더 노말 케이스인가
// TODO: setter 보호하는 방법
@Entity
@Table(name = "categories")
@SQLDelete(sql = "UPDATE categories SET deleted = true, deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
public class Category {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Setter
    @Column(nullable = false, length = 100)
    private String name;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;
    
    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY)
    @OrderBy("name ASC")
    private List<Category> children = new ArrayList<>();
    
    @Setter
    @Column(nullable = false)
    private Integer depth = 0;
    
    @Setter
    @Column(nullable = false)
    private boolean deleted = false;
    
    @Setter
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    
    // JPA를 위한 기본 생성자
    protected Category() {
    }
    
    // 비즈니스 로직을 위한 생성자
    public Category(String name) {
        this.name = name;
        this.depth = 0;
        this.deleted = false;
    }
    
    // 부모-자식 관계 설정 메서드
    public void setParent(Category parent) {
        this.parent = parent;
        if (parent != null) {
            this.depth = parent.getDepth() + 1;
        }
    }
    
    // Soft Delete 상태 확인
    public boolean isDeleted() {
        return deleted;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public String getName() {
        return name;
    }

    public Category getParent() {
        return parent;
    }
    
    public List<Category> getChildren() {
        return children;
    }
    
    public Integer getDepth() {
        return depth;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

}