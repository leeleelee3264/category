package me.leelee.category.service;

import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryResult;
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

import java.util.List;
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
        // TODO: 혼자 외롭게 떨어져있는 setup ㅠㅠ 이것도 fixture와 함께 손을 봐야 할듯
        parentCategory = new Category("전자제품");
        setFieldValue(parentCategory, "id", 1L);
        setFieldValue(parentCategory, "depth", 0);
    }

    @Nested
    @DisplayName("루트 카테고리 생성")
    class CreateCategory {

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
            CategoryResult result = categoryService.createCategory(request);

            // then
            assertThat(result.id()).isEqualTo(1L);
            assertThat(result.name()).isEqualTo("전자제품");
            assertThat(result.parentId()).isNull();
            
            verify(categoryRepository, times(1)).existsByNameAndParentId("전자제품", null);
            verify(categoryRepository, times(1)).save(any(Category.class));
        }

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
            CategoryResult result = categoryService.createCategory(request);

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
    }

    @Nested
    @DisplayName("카테고리 조회")
    class ReadCategory {

        @Test
        @DisplayName("성공 - 전체 카테고리 트리 조회")
        void getAllCategoriesAsTree_Success() {
            // given
            // 루트 카테고리들
            // TODO: fixture를 따로 빼둬야 할 거 같음. 이것 떄문에 테스트코드 분량이 너무 길어짐
            Category electronics = new Category("전자제품");
            setFieldValue(electronics, "id", 1L);
            setFieldValue(electronics, "depth", 0);
            
            Category fashion = new Category("패션");
            setFieldValue(fashion, "id", 2L);
            setFieldValue(fashion, "depth", 0);
            
            // 전자제품의 자식들
            Category smartphone = new Category("스마트폰");
            setFieldValue(smartphone, "id", 3L);
            setFieldValue(smartphone, "parent", electronics);
            setFieldValue(smartphone, "depth", 1);
            electronics.getChildren().add(smartphone);
            
            Category laptop = new Category("노트북");
            setFieldValue(laptop, "id", 4L);
            setFieldValue(laptop, "parent", electronics);
            setFieldValue(laptop, "depth", 1);
            electronics.getChildren().add(laptop);
            
            // 스마트폰의 자식
            Category samsung = new Category("삼성");
            setFieldValue(samsung, "id", 5L);
            setFieldValue(samsung, "parent", smartphone);
            setFieldValue(samsung, "depth", 2);
            smartphone.getChildren().add(samsung);
            
            given(categoryRepository.findAll())
                    .willReturn(List.of(electronics, fashion, smartphone, laptop, samsung));

            // when
            List<CategoryResult> result = categoryService.getAllCategories();

            // then
            assertThat(result).hasSize(2); // 루트 카테고리 2개
            
            // 전자제품 검증
            CategoryResult electronicsResult = result.stream()
                    .filter(c -> c.name().equals("전자제품"))
                    .findFirst().orElseThrow();
            assertThat(electronicsResult.id()).isEqualTo(1L);
            assertThat(electronicsResult.children()).hasSize(2);
            
            // 스마트폰 검증 (전자제품의 자식)
            CategoryResult smartphoneResult = electronicsResult.children().stream()
                    .filter(c -> c.name().equals("스마트폰"))
                    .findFirst().orElseThrow();
            assertThat(smartphoneResult.id()).isEqualTo(3L);
            assertThat(smartphoneResult.parentId()).isEqualTo(1L);
            assertThat(smartphoneResult.children()).hasSize(1);
            
            // 삼성 검증 (스마트폰의 자식)
            CategoryResult samsungResult = smartphoneResult.children().get(0);
            assertThat(samsungResult.id()).isEqualTo(5L);
            assertThat(samsungResult.name()).isEqualTo("삼성");
            assertThat(samsungResult.parentId()).isEqualTo(3L);
            assertThat(samsungResult.children()).isEmpty();
            
            verify(categoryRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("성공 - 빈 카테고리 목록 조회")
        void getAllCategoriesAsTree_EmptyList_Success() {
            // given
            given(categoryRepository.findAll())
                    .willReturn(List.of());

            // when
            List<CategoryResult> result = categoryService.getAllCategories();

            // then
            assertThat(result).isEmpty();
            verify(categoryRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("성공 - 특정 카테고리와 하위 트리 조회")
        void getCategoryWithChildren_Success() {
            // given
            Category electronics = new Category("전자제품");
            setFieldValue(electronics, "id", 1L);
            setFieldValue(electronics, "depth", 0);
            
            Category smartphone = new Category("스마트폰");
            setFieldValue(smartphone, "id", 2L);
            setFieldValue(smartphone, "parent", electronics);
            setFieldValue(smartphone, "depth", 1);
            electronics.getChildren().add(smartphone);
            
            Category samsung = new Category("삼성");
            setFieldValue(samsung, "id", 3L);
            setFieldValue(samsung, "parent", smartphone);
            setFieldValue(samsung, "depth", 2);
            smartphone.getChildren().add(samsung);
            
            given(categoryRepository.findById(1L))
                    .willReturn(Optional.of(electronics));

            // when
            CategoryResult result = categoryService.getCategoryWithChildren(1L);

            // then
            assertThat(result.id()).isEqualTo(1L);
            assertThat(result.name()).isEqualTo("전자제품");
            assertThat(result.parentId()).isNull();
            assertThat(result.children()).hasSize(1);
            
            // 스마트폰 검증
            CategoryResult smartphoneResult = result.children().get(0);
            assertThat(smartphoneResult.id()).isEqualTo(2L);
            assertThat(smartphoneResult.children()).hasSize(1);
            
            // 삼성 검증
            CategoryResult samsungResult = smartphoneResult.children().get(0);
            assertThat(samsungResult.id()).isEqualTo(3L);
            assertThat(samsungResult.name()).isEqualTo("삼성");
            
            verify(categoryRepository, times(1)).findById(1L);
        }

        @Test
        @DisplayName("실패 - 존재하지 않는 카테고리 조회")
        void getCategoryWithChildren_NotFound_Fail() {
            // given
            given(categoryRepository.findById(999L))
                    .willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> categoryService.getCategoryWithChildren(999L))
                    .isInstanceOf(CategoryException.NotFound.class)
                    .hasMessageContaining("카테고리를 찾을 수 없습니다: 999");
            
            verify(categoryRepository, times(1)).findById(999L);
        }
    }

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