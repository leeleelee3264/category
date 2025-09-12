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

            parent.getChildren().add(this);
        }
    }

    public void updateName(String name) {
        this.name = name;
    }

    public void moveToRoot() {
        if (isRoot()) {
            return;
        }
        
        this.parent.getChildren().remove(this);
        this.parent = null;
        
        this.depth = 0;
        recalculateChildrenDepth();
    }

    public void moveToParent(Category newParent) {
        if (!isRoot()) {
            this.parent.getChildren().remove(this);
        }
        
        this.parent = newParent;
        newParent.getChildren().add(this);
        
        this.depth = newParent.getDepth() + 1;
        recalculateChildrenDepth();
    }

    public boolean isRoot() {
        return parent == null;
    }

    private void recalculateDepth() {
        this.depth = parent.getDepth() + 1;
        recalculateChildrenDepth();
    }

    private void recalculateChildrenDepth() {
        for (Category child : children) {
            child.recalculateDepth();
        }
    }

    public boolean isDescendantOf(Category potentialAncestor) {
        if (potentialAncestor == null) {
            return false;
        }
        
        Category current = this;
        while (current != null) {
            if (current.equals(potentialAncestor)) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    public void detachFromParent() {
        if (this.parent != null) {
            this.parent.getChildren().remove(this);
            this.parent = null;
        }
    }
}