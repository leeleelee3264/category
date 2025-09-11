package me.leelee.category.service;

import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryDto;
import me.leelee.category.exception.CategoryException;
import me.leelee.category.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService 유닛 테스트")
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    private Category parentCategory;
    private Category savedCategory;

    @BeforeEach
    void setUp() {
        parentCategory = new Category("전자제품");
        setFieldValue(parentCategory, "id", 1L);
        setFieldValue(parentCategory, "depth", 0);
    }

    @Nested
    @DisplayName("루트 카테고리 생성")
    class CreateRootCategory {

        @Test
        @DisplayName("성공 - 루트 카테고리 생성")
        void createRootCategory_Success() {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("전자제품", null);
            Category newCategory = new Category("전자제품");
            
            savedCategory = new Category("전자제품");
            setFieldValue(savedCategory, "id", 1L);
            setFieldValue(savedCategory, "depth", 0);

            given(categoryRepository.existsByNameAndParentId("전자제품", null))
                    .willReturn(false);
            given(categoryRepository.save(any(Category.class)))
                    .willReturn(savedCategory);

            // when
            CategoryDto result = categoryService.createCategory(request);

            // then
            assertThat(result.id()).isEqualTo(1L);
            assertThat(result.name()).isEqualTo("전자제품");
            assertThat(result.parentId()).isNull();
            
            verify(categoryRepository, times(1)).existsByNameAndParentId("전자제품", null);
            verify(categoryRepository, times(1)).save(any(Category.class));
        }

        @Test
        @DisplayName("실패 - 동일한 이름의 루트 카테고리가 이미 존재")
        void createRootCategory_DuplicateName_Fail() {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("전자제품", null);

            given(categoryRepository.existsByNameAndParentId("전자제품", null))
                    .willReturn(true);

            // when & then
            assertThatThrownBy(() -> categoryService.createCategory(request))
                    .isInstanceOf(CategoryException.DuplicateName.class)
                    .hasMessageContaining("같은 부모 아래에 '전자제품' 이름의 카테고리가 이미 존재합니다");
            
            verify(categoryRepository, never()).save(any(Category.class));
        }
    }

    @Nested
    @DisplayName("자식 카테고리 생성")
    class CreateChildCategory {

        @Test
        @DisplayName("성공 - 자식 카테고리 생성")
        void createChildCategory_Success() {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("스마트폰", 1L);
            
            savedCategory = new Category("스마트폰");
            setFieldValue(savedCategory, "id", 2L);
            setFieldValue(savedCategory, "parent", parentCategory);
            setFieldValue(savedCategory, "depth", 1);

            given(categoryRepository.findById(1L))
                    .willReturn(Optional.of(parentCategory));
            given(categoryRepository.existsByNameAndParentId("스마트폰", 1L))
                    .willReturn(false);
            given(categoryRepository.save(any(Category.class)))
                    .willReturn(savedCategory);

            // when
            CategoryDto result = categoryService.createCategory(request);

            // then
            assertThat(result.id()).isEqualTo(2L);
            assertThat(result.name()).isEqualTo("스마트폰");
            assertThat(result.parentId()).isEqualTo(1L);
            
            verify(categoryRepository, times(1)).findById(1L);
            verify(categoryRepository, times(1)).existsByNameAndParentId("스마트폰", 1L);
            verify(categoryRepository, times(1)).save(any(Category.class));
        }

        @Test
        @DisplayName("실패 - 부모 카테고리를 찾을 수 없음")
        void createChildCategory_ParentNotFound_Fail() {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("스마트폰", 999L);

            given(categoryRepository.findById(999L))
                    .willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> categoryService.createCategory(request))
                    .isInstanceOf(CategoryException.NotFound.class)
                    .hasMessageContaining("카테고리를 찾을 수 없습니다: 999");
            
            verify(categoryRepository, never()).existsByNameAndParentId(anyString(), anyLong());
            verify(categoryRepository, never()).save(any(Category.class));
        }

        @Test
        @DisplayName("실패 - 부모와 동일한 이름")
        void createChildCategory_SameNameAsParent_Fail() {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("전자제품", 1L);

            given(categoryRepository.findById(1L))
                    .willReturn(Optional.of(parentCategory));

            // when & then
            assertThatThrownBy(() -> categoryService.createCategory(request))
                    .isInstanceOf(CategoryException.DuplicateName.class)
                    .hasMessageContaining("부모 카테고리와 동일한 '전자제품' 이름의 카테고리는 생성할 수 없습니다.");
            
            verify(categoryRepository, never()).save(any(Category.class));
        }

        @Test
        @DisplayName("실패 - 형제와 동일한 이름")
        void createChildCategory_SameNameAsSibling_Fail() {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("스마트폰", 1L);

            given(categoryRepository.findById(1L))
                    .willReturn(Optional.of(parentCategory));
            given(categoryRepository.existsByNameAndParentId("스마트폰", 1L))
                    .willReturn(true);

            // when & then
            assertThatThrownBy(() -> categoryService.createCategory(request))
                    .isInstanceOf(CategoryException.DuplicateName.class)
                    .hasMessageContaining("같은 부모 아래에 '스마트폰' 이름의 카테고리가 이미 존재합니다");
            
            verify(categoryRepository, never()).save(any(Category.class));
        }

        @Test
        @DisplayName("성공 - 다단계 카테고리 생성 (3단계)")
        void createMultiLevelCategory_Success() {
            // given
            // 1단계: 전자제품
            Category level1 = new Category("전자제품");
            setFieldValue(level1, "id", 1L);
            setFieldValue(level1, "depth", 0);
            
            // 2단계: 스마트폰
            Category level2 = new Category("스마트폰");
            setFieldValue(level2, "id", 2L);
            setFieldValue(level2, "parent", level1);
            setFieldValue(level2, "depth", 1);
            
            // 3단계 생성 요청: 삼성
            CategoryCreateRequest request = new CategoryCreateRequest("삼성", 2L);
            
            Category level3 = new Category("삼성");
            setFieldValue(level3, "id", 3L);
            setFieldValue(level3, "parent", level2);
            setFieldValue(level3, "depth", 2);

            given(categoryRepository.findById(2L))
                    .willReturn(Optional.of(level2));
            given(categoryRepository.existsByNameAndParentId("삼성", 2L))
                    .willReturn(false);
            given(categoryRepository.save(any(Category.class)))
                    .willReturn(level3);

            // when
            CategoryDto result = categoryService.createCategory(request);

            // then
            assertThat(result.id()).isEqualTo(3L);
            assertThat(result.name()).isEqualTo("삼성");
            assertThat(result.parentId()).isEqualTo(2L);
        }
    }

    @Test
    @DisplayName("DB 접속 실패 시 DataAccessException 전파")
    void propagateDataAccessException() {
        // given
        CategoryCreateRequest request = new CategoryCreateRequest("전자제품", null);
        
        // Repository에서 DataAccessException 발생 시뮬레이션
        given(categoryRepository.existsByNameAndParentId("전자제품", null))
                .willReturn(false);
        given(categoryRepository.save(any(Category.class)))
                .willThrow(new DataAccessResourceFailureException("DB Connection failed"));

        // when & then
        // Service는 DataAccessException을 그대로 전파해야 함
        assertThatThrownBy(() -> categoryService.createCategory(request))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("DB Connection failed");
        
        // save 호출까지는 진행되었는지 확인
        verify(categoryRepository, times(1)).existsByNameAndParentId("전자제품", null);
        verify(categoryRepository, times(1)).save(any(Category.class));
    }

    // TODO: Entity의 Setter 처리에 따라서 향후의 방향을 고려해봐야 하는 메소드
    private void setFieldValue(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("Failed to set field value", e);
        }
    }
}