package me.leelee.category.service;

import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryResult;
import me.leelee.category.dto.CategoryUpdateRequest;
import me.leelee.category.exception.CategoryException;
import me.leelee.category.repository.CategoryRepository;
import me.leelee.category.validator.CategoryValidator;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService 유닛 테스트")
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryValidator categoryValidator;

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
    @DisplayName("카테고리 생성")
    class CreateCategory {

        @Test
        @DisplayName("성공 - 루트 카테고리 생성")
        void createRootCategory_Success() {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("전자제품", null);
            
            savedCategory = new Category("전자제품");
            setFieldValue(savedCategory, "id", 1L);
            setFieldValue(savedCategory, "depth", 0);

            // Validator는 검증 통과
            doNothing().when(categoryValidator)
                    .validateName(eq("전자제품"), isNull(), isNull());
            given(categoryRepository.save(any(Category.class)))
                    .willReturn(savedCategory);

            // when
            CategoryResult result = categoryService.createCategory(request);

            // then
            assertThat(result.id()).isEqualTo(1L);
            assertThat(result.name()).isEqualTo("전자제품");
            assertThat(result.parentId()).isNull();
            
            verify(categoryValidator).validateName("전자제품", null, null);
            verify(categoryRepository).save(any(Category.class));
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
            // Validator는 검증 통과
            doNothing().when(categoryValidator)
                    .validateName(eq("스마트폰"), eq(1L), eq(parentCategory));
            given(categoryRepository.save(any(Category.class)))
                    .willReturn(savedCategory);

            // when
            CategoryResult result = categoryService.createCategory(request);

            // then
            assertThat(result.id()).isEqualTo(2L);
            assertThat(result.name()).isEqualTo("스마트폰");
            assertThat(result.parentId()).isEqualTo(1L);

            verify(categoryRepository).findById(1L);
            verify(categoryValidator).validateName("스마트폰", 1L, parentCategory);
            verify(categoryRepository).save(any(Category.class));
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

            verify(categoryRepository).findById(999L);
            verify(categoryValidator, never()).validateName(anyString(), anyLong(), any());
            verify(categoryRepository, never()).save(any(Category.class));
        }

        @Test
        @DisplayName("실패 - Validator에서 예외 발생")
        void createCategory_ValidationFail() {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("전자제품", 1L);

            given(categoryRepository.findById(1L))
                    .willReturn(Optional.of(parentCategory));
            doThrow(new CategoryException.DuplicateName("부모 카테고리와 동일한 이름"))
                    .when(categoryValidator)
                    .validateName(eq("전자제품"), eq(1L), eq(parentCategory));

            // when & then
            assertThatThrownBy(() -> categoryService.createCategory(request))
                    .isInstanceOf(CategoryException.DuplicateName.class)
                    .hasMessageContaining("부모 카테고리와 동일한 이름");

            verify(categoryRepository).findById(1L);
            verify(categoryValidator).validateName("전자제품", 1L, parentCategory);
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
            
            given(categoryRepository.findAllWithChildren())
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
            
            verify(categoryRepository, times(1)).findAllWithChildren();
        }

        @Test
        @DisplayName("성공 - 빈 카테고리 목록 조회")
        void getAllCategoriesAsTree_EmptyList_Success() {
            // given
            given(categoryRepository.findAllWithChildren())
                    .willReturn(List.of());

            // when
            List<CategoryResult> result = categoryService.getAllCategories();

            // then
            assertThat(result).isEmpty();
            verify(categoryRepository, times(1)).findAllWithChildren();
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
            
            given(categoryRepository.findByIdWithChildren(1L))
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
            
            verify(categoryRepository, times(1)).findByIdWithChildren(1L);
        }

        @Test
        @DisplayName("실패 - 존재하지 않는 카테고리 조회")
        void getCategoryWithChildren_NotFound_Fail() {
            // given
            given(categoryRepository.findByIdWithChildren(999L))
                    .willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> categoryService.getCategoryWithChildren(999L))
                    .isInstanceOf(CategoryException.NotFound.class)
                    .hasMessageContaining("카테고리를 찾을 수 없습니다: 999");
            
            verify(categoryRepository, times(1)).findByIdWithChildren(999L);
        }
    }

    @Nested
    @DisplayName("카테고리 수정")
    class UpdateCategory {

        @Test
        @DisplayName("성공 - 이름만 변경 (부모 변경 안 함)")
        void updateCategory_OnlyName_Success() {
            // given: 기존에 부모가 있는 카테고리에서 이름만 변경, parentId는 무시됨
            Category existingCategory = new Category("전자제품");
            Category parentCategory = new Category("제품");
            setFieldValue(existingCategory, "id", 1L);
            setFieldValue(existingCategory, "parent", parentCategory);
            setFieldValue(existingCategory, "depth", 1);
            setFieldValue(parentCategory, "id", 2L);
            setFieldValue(parentCategory, "depth", 0);

            CategoryUpdateRequest request = new CategoryUpdateRequest("디지털기기", 999L, false);

            given(categoryRepository.findById(1L))
                    .willReturn(Optional.of(existingCategory));
            doNothing().when(categoryValidator)
                    .validateName("디지털기기", 2L, parentCategory);
            given(categoryRepository.save(existingCategory))
                    .willReturn(existingCategory);

            // when
            CategoryResult result = categoryService.updateCategory(1L, request);

            // then
            assertThat(result.id()).isEqualTo(1L);
            assertThat(result.name()).isEqualTo("디지털기기");
            assertThat(result.parentId()).isEqualTo(2L); // 기존 부모 유지
            assertThat(existingCategory.getName()).isEqualTo("디지털기기");

            verify(categoryRepository).findById(1L);
            verify(categoryRepository, never()).findById(999L); // parentId=999L이지만 changeParent=false라서 조회 안함
            verify(categoryValidator).validateName("디지털기기", 2L, parentCategory);
            verify(categoryValidator, never()).validateCircularReference(any(), any()); // changeParent=false라서 호출 안됨
            verify(categoryRepository).save(existingCategory);
        }

        @Test
        @DisplayName("성공 - 이름 변경 & 루트로 이동")
        void updateCategory_NameAndMoveToRoot_Success() {
            // given: 자식 카테고리를 루트로 이동하면서 이름도 변경
            Category existingCategory = new Category("스마트폰");
            Category oldParent = new Category("전자제품");
            setFieldValue(existingCategory, "id", 2L);
            setFieldValue(existingCategory, "parent", oldParent);
            setFieldValue(existingCategory, "depth", 1);
            setFieldValue(oldParent, "id", 1L);
            setFieldValue(oldParent, "depth", 0);

            CategoryUpdateRequest request = new CategoryUpdateRequest("모바일기기", null, true);

            given(categoryRepository.findById(2L))
                    .willReturn(Optional.of(existingCategory));
            doNothing().when(categoryValidator)
                    .validateName("스마트폰", null, null); // updateParent에서 기존 이름으로 호출
            doNothing().when(categoryValidator)
                    .validateName("모바일기기", null, null); // updateName에서 새 이름으로 호출
            doNothing().when(categoryValidator)
                    .validateCircularReference(existingCategory, null);
            given(categoryRepository.save(existingCategory))
                    .willReturn(existingCategory);

            // when
            CategoryResult result = categoryService.updateCategory(2L, request);

            // then
            assertThat(result.id()).isEqualTo(2L);
            assertThat(result.name()).isEqualTo("모바일기기");
            assertThat(result.parentId()).isNull();
            assertThat(existingCategory.getName()).isEqualTo("모바일기기");
            assertThat(existingCategory.getDepth()).isEqualTo(0); // 루트로 이동

            verify(categoryRepository).findById(2L);
            verify(categoryValidator).validateName("스마트폰", null, null); // updateParent에서 호출
            verify(categoryValidator).validateName("모바일기기", null, null); // updateName에서 호출
            verify(categoryValidator).validateCircularReference(existingCategory, null);
            verify(categoryRepository).save(existingCategory);
        }

        @Test
        @DisplayName("성공 - 이름 변경 & 부모 변경")
        void updateCategory_NameAndParent_Success() {
            // given: 다른 부모로 이동하면서 이름도 변경
            Category existingCategory = new Category("노트북");
            Category oldParent = new Category("전자제품");
            Category newParent = new Category("컴퓨터");
            
            setFieldValue(existingCategory, "id", 3L);
            setFieldValue(existingCategory, "parent", oldParent);
            setFieldValue(existingCategory, "depth", 1);
            setFieldValue(oldParent, "id", 1L);
            setFieldValue(oldParent, "depth", 0);
            setFieldValue(newParent, "id", 2L);
            setFieldValue(newParent, "depth", 0);

            CategoryUpdateRequest request = new CategoryUpdateRequest("랩톱", 2L, true);

            given(categoryRepository.findById(3L))
                    .willReturn(Optional.of(existingCategory));
            given(categoryRepository.findById(2L))
                    .willReturn(Optional.of(newParent));
            doNothing().when(categoryValidator)
                    .validateName("노트북", 2L, newParent); // updateParent에서 기존 이름으로 호출
            doNothing().when(categoryValidator)
                    .validateName("랩톱", 2L, newParent); // updateName에서 새 이름으로 호출
            doNothing().when(categoryValidator)
                    .validateCircularReference(existingCategory, newParent);
            given(categoryRepository.save(existingCategory))
                    .willReturn(existingCategory);

            // when
            CategoryResult result = categoryService.updateCategory(3L, request);

            // then
            assertThat(result.id()).isEqualTo(3L);
            assertThat(result.name()).isEqualTo("랩톱");
            assertThat(result.parentId()).isEqualTo(2L);
            assertThat(existingCategory.getName()).isEqualTo("랩톱");
            assertThat(existingCategory.getDepth()).isEqualTo(1);

            verify(categoryRepository).findById(3L);
            verify(categoryRepository).findById(2L);
            verify(categoryValidator).validateName("노트북", 2L, newParent); // updateParent에서 호출
            verify(categoryValidator).validateName("랩톱", 2L, newParent); // updateName에서 호출
            verify(categoryValidator).validateCircularReference(existingCategory, newParent);
            verify(categoryRepository).save(existingCategory);
        }

        @Test
        @DisplayName("실패 - 존재하지 않는 카테고리 수정")
        void updateCategory_NotFound_Fail() {
            // given
            CategoryUpdateRequest request = new CategoryUpdateRequest("새이름", null, false);

            given(categoryRepository.findById(999L))
                    .willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> categoryService.updateCategory(999L, request))
                    .isInstanceOf(CategoryException.NotFound.class)
                    .hasMessageContaining("카테고리를 찾을 수 없습니다: 999");

            verify(categoryRepository).findById(999L);
            verify(categoryValidator, never()).validateName(anyString(), anyLong(), any());
            verify(categoryValidator, never()).validateCircularReference(any(), any());
            verify(categoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("실패 - 부모 카테고리를 찾을 수 없음")
        void updateCategory_ParentNotFound_Fail() {
            // given
            Category existingCategory = new Category("스마트폰");
            setFieldValue(existingCategory, "id", 2L);

            CategoryUpdateRequest request = new CategoryUpdateRequest("모바일", 999L, true);

            given(categoryRepository.findById(2L))
                    .willReturn(Optional.of(existingCategory));
            given(categoryRepository.findById(999L))
                    .willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> categoryService.updateCategory(2L, request))
                    .isInstanceOf(CategoryException.NotFound.class)
                    .hasMessageContaining("카테고리를 찾을 수 없습니다: 999");

            verify(categoryRepository).findById(2L);
            verify(categoryRepository).findById(999L);
            verify(categoryValidator, never()).validateName(anyString(), anyLong(), any());
            verify(categoryValidator, never()).validateCircularReference(any(), any());
            verify(categoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("실패 - Validator에서 예외 발생시 전파")
        void updateCategory_ValidationFail() {
            // given
            Category existingCategory = new Category("스마트폰");
            setFieldValue(existingCategory, "id", 2L);

            CategoryUpdateRequest request = new CategoryUpdateRequest("전자제품", null, false);

            given(categoryRepository.findById(2L))
                    .willReturn(Optional.of(existingCategory));
            doThrow(new CategoryException.DuplicateName("부모 카테고리와 동일한 이름"))
                    .when(categoryValidator)
                    .validateName("전자제품", null, null);

            // when & then
            assertThatThrownBy(() -> categoryService.updateCategory(2L, request))
                    .isInstanceOf(CategoryException.DuplicateName.class)
                    .hasMessageContaining("부모 카테고리와 동일한 이름");

            verify(categoryRepository).findById(2L);
            verify(categoryValidator).validateName("전자제품", null, null);
            verify(categoryValidator, never()).validateCircularReference(any(), any());
            verify(categoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("성공 - 부모만 변경 (이름 변경 안 함)")
        void updateCategory_OnlyParent_Success() {
            // given: 이름은 그대로 두고 부모만 변경
            Category existingCategory = new Category("스마트폰");
            Category oldParent = new Category("전자제품");
            Category newParent = new Category("모바일기기");
            
            setFieldValue(existingCategory, "id", 2L);
            setFieldValue(existingCategory, "parent", oldParent);
            setFieldValue(existingCategory, "depth", 1);
            setFieldValue(oldParent, "id", 1L);
            setFieldValue(oldParent, "depth", 0);
            setFieldValue(newParent, "id", 3L);
            setFieldValue(newParent, "depth", 0);

            CategoryUpdateRequest request = new CategoryUpdateRequest(null, 3L, true);

            given(categoryRepository.findById(2L))
                    .willReturn(Optional.of(existingCategory));
            given(categoryRepository.findById(3L))
                    .willReturn(Optional.of(newParent));
            doNothing().when(categoryValidator)
                    .validateCircularReference(existingCategory, newParent);
            doNothing().when(categoryValidator)
                    .validateName("스마트폰", 3L, newParent);
            given(categoryRepository.save(existingCategory))
                    .willReturn(existingCategory);

            // when
            CategoryResult result = categoryService.updateCategory(2L, request);

            // then
            assertThat(result.id()).isEqualTo(2L);
            assertThat(result.name()).isEqualTo("스마트폰"); // 이름 변경 없음
            assertThat(result.parentId()).isEqualTo(3L);
            assertThat(existingCategory.getName()).isEqualTo("스마트폰");

            verify(categoryRepository).findById(2L);
            verify(categoryRepository).findById(3L);
            verify(categoryValidator).validateCircularReference(existingCategory, newParent);
            verify(categoryValidator).validateName("스마트폰", 3L, newParent);
            verify(categoryRepository).save(existingCategory);
        }
    }

    @Nested
    @DisplayName("카테고리 삭제")
    class DeleteCategory {

        @Test
        @DisplayName("성공 - 말단 카테고리 삭제")
        void deleteCategory_LeafCategory_Success() {
            // given
            Category leafCategory = new Category("스마트폰");
            setFieldValue(leafCategory, "id", 3L);
            setFieldValue(leafCategory, "depth", 1);

            given(categoryRepository.findByIdWithChildren(3L))
                    .willReturn(Optional.of(leafCategory));
            doNothing().when(categoryValidator)
                    .validateHasNoChildren(leafCategory);

            // when
            categoryService.deleteCategory(3L);

            // then
            verify(categoryRepository).findByIdWithChildren(3L);
            verify(categoryValidator).validateHasNoChildren(leafCategory);
            verify(categoryRepository).delete(leafCategory);
        }

        @Test
        @DisplayName("성공 - 자식 없는 루트 카테고리 삭제")
        void deleteCategory_RootCategoryWithoutChildren_Success() {
            // given
            Category rootCategory = new Category("전자제품");
            setFieldValue(rootCategory, "id", 1L);
            setFieldValue(rootCategory, "depth", 0);

            given(categoryRepository.findByIdWithChildren(1L))
                    .willReturn(Optional.of(rootCategory));
            doNothing().when(categoryValidator)
                    .validateHasNoChildren(rootCategory);

            // when
            categoryService.deleteCategory(1L);

            // then
            verify(categoryRepository).findByIdWithChildren(1L);
            verify(categoryValidator).validateHasNoChildren(rootCategory);
            verify(categoryRepository).delete(rootCategory);
        }

        @Test
        @DisplayName("실패 - 자식이 있는 카테고리 삭제 불가")
        void deleteCategory_CategoryWithChildren_Fail() {
            // given
            Category parentWithChildren = new Category("전자제품");
            setFieldValue(parentWithChildren, "id", 1L);
            setFieldValue(parentWithChildren, "depth", 0);

            given(categoryRepository.findByIdWithChildren(1L))
                    .willReturn(Optional.of(parentWithChildren));
            doThrow(new CategoryException.HasChildren("하위 카테고리가 존재하는 카테고리는 삭제할 수 없습니다"))
                    .when(categoryValidator)
                    .validateHasNoChildren(parentWithChildren);

            // when & then
            assertThatThrownBy(() -> categoryService.deleteCategory(1L))
                    .isInstanceOf(CategoryException.HasChildren.class)
                    .hasMessageContaining("하위 카테고리가 존재하는 카테고리는 삭제할 수 없습니다");

            verify(categoryRepository).findByIdWithChildren(1L);
            verify(categoryValidator).validateHasNoChildren(parentWithChildren);
            verify(categoryRepository, never()).delete(any());
        }

        @Test
        @DisplayName("실패 - 존재하지 않는 카테고리 삭제")
        void deleteCategory_NotFound_Fail() {
            // given
            given(categoryRepository.findByIdWithChildren(999L))
                    .willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> categoryService.deleteCategory(999L))
                    .isInstanceOf(CategoryException.NotFound.class)
                    .hasMessageContaining("카테고리를 찾을 수 없습니다: 999");

            verify(categoryRepository).findByIdWithChildren(999L);
            verify(categoryValidator, never()).validateHasNoChildren(any());
            verify(categoryRepository, never()).delete(any());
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