package me.leelee.category.validator;

import me.leelee.category.domain.Category;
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

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryValidator 유닛 테스트")
class CategoryValidatorTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryValidator categoryValidator;

    private Category parentCategory;

    @BeforeEach
    void setUp() {
        // TODO: 테스트들끼리 가라 데이터 만드는 방법 통일 필요
        parentCategory = createCategory(1L, "전자제품", null);
    }

    @Nested
    @DisplayName("부모와 같은 이름 검증")
    class ValidateNameNotSameAsParent {

        @Test
        @DisplayName("성공 - 루트 카테고리")
        void validateNameUniqueness_ParentIsNull_Success() {
            // given & when & then
            assertThatCode(() -> 
                categoryValidator.validateName("전자제품", null, null))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("성공 - 부모와 다른 이름")
        void validateNameUniqueness_DifferentFromParent_Success() {
            // given
            given(categoryRepository.existsByNameAndParentId("스마트폰", 1L))
                    .willReturn(false);

            // when & then
            assertThatCode(() -> 
                categoryValidator.validateName("스마트폰", 1L, parentCategory))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("실패 - 부모와 같은 이름")
        void validateNameUniqueness_SameAsParent_Fail() {
            // given & when & then
            assertThatThrownBy(() -> 
                categoryValidator.validateName("전자제품", 1L, parentCategory))
                .isInstanceOf(CategoryException.DuplicateName.class)
                .hasMessageContaining("부모 카테고리와 동일한 '전자제품' 이름은 사용할 수 없습니다");
        }
    }

    @Nested
    @DisplayName("형제간 같은 이름 검증")
    class ValidateNameUniquenessAmongSiblings {

        @Test
        @DisplayName("성공 - 루트 카테고리간 중복 없음")
        void validateNameUniqueness_NoRootDuplicate_Success() {
            // given
            given(categoryRepository.existsByNameAndParentId("전자제품", null))
                    .willReturn(false);

            // when & then
            assertThatCode(() ->
                    categoryValidator.validateName("전자제품", null, null))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("실패 - 루트 카테고리간 중복 존재")
        void validateNameUniqueness_RootDuplicate_Fail() {
            // given
            given(categoryRepository.existsByNameAndParentId("전자제품", null))
                    .willReturn(true);

            // when & then
            assertThatThrownBy(() ->
                    categoryValidator.validateName("전자제품", null, null))
                    .isInstanceOf(CategoryException.DuplicateName.class)
                    .hasMessageContaining("동일 위치에 '전자제품' 카테고리가 이미 존재합니다");
        }

        @Test
        @DisplayName("성공 - 같은 부모 아래 중복 이름 없음")
        void validateNameUniqueness_NoSiblingDuplicate_Success() {
            // given
            given(categoryRepository.existsByNameAndParentId("스마트폰", 1L))
                    .willReturn(false);

            // when & then
            assertThatCode(() -> 
                categoryValidator.validateName("스마트폰", 1L, parentCategory))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("실패 - 같은 부모 아래 중복 이름 존재")
        void validateNameUniqueness_SiblingDuplicate_Fail() {
            // given
            given(categoryRepository.existsByNameAndParentId("스마트폰", 1L))
                    .willReturn(true);

            // when & then
            assertThatThrownBy(() -> 
                categoryValidator.validateName("스마트폰", 1L, parentCategory))
                .isInstanceOf(CategoryException.DuplicateName.class)
                .hasMessageContaining("동일 위치에 '스마트폰' 카테고리가 이미 존재합니다");
        }
    }

    @Nested
    @DisplayName("복합 시나리오 검증")
    class ComplexValidationScenarios {

        @Test
        @DisplayName("성공 - 다른 부모 아래 같은 이름 허용")
        void validateNameUniqueness_SameNameDifferentParent_Success() {
            // given - 부모 ID가 2인 다른 부모
            Category otherParent = createCategory(2L, "패션", null);
            given(categoryRepository.existsByNameAndParentId("커버", 2L))
                    .willReturn(false);

            // when & then - 다른 부모 아래서는 같은 이름 허용
            assertThatCode(() -> 
                categoryValidator.validateName("커버", 2L, otherParent))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("실패 - 부모와 같은 이름이면서 형제와도 중복")
        void validateNameUniqueness_BothParentAndSiblingDuplicate_Fail() {
            // given - 부모와 같은 이름이므로 Repository 체크까지 가지 않음
            
            // when & then - 부모 검증에서 먼저 실패
            assertThatThrownBy(() -> 
                categoryValidator.validateName("전자제품", 1L, parentCategory))
                .isInstanceOf(CategoryException.DuplicateName.class)
                .hasMessageContaining("부모 카테고리와 동일한");
        }
    }

    @Nested
    @DisplayName("삭제 가능 여부 검증")
    class ValidateHasNoChildren {

        @Test
        @DisplayName("성공 - 자식이 없는 말단 카테고리")
        void validateHasNoChildren_LeafCategory_Success() {
            // given
            Category leafCategory = createCategory(3L, "스마트폰", parentCategory);
            // 자식이 없는 상태로 설정됨 (기본)

            // when & then
            assertThatCode(() -> 
                categoryValidator.validateHasNoChildren(leafCategory))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("성공 - 자식이 없는 루트 카테고리")
        void validateHasNoChildren_RootCategoryWithoutChildren_Success() {
            // given
            Category rootCategory = createCategory(1L, "전자제품", null);
            // 자식이 없는 상태로 설정됨 (기본)

            // when & then
            assertThatCode(() -> 
                categoryValidator.validateHasNoChildren(rootCategory))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("실패 - 자식이 있는 카테고리는 삭제 불가")
        void validateHasNoChildren_CategoryWithChildren_Fail() {
            // given
            Category parentCategoryWithChild = createCategory(1L, "전자제품", null);
            Category childCategory = createCategory(2L, "스마트폰", parentCategoryWithChild);
            parentCategoryWithChild.getChildren().add(childCategory);

            // when & then
            assertThatThrownBy(() -> 
                categoryValidator.validateHasNoChildren(parentCategoryWithChild))
                .isInstanceOf(CategoryException.HasChildren.class)
                .hasMessageContaining("하위 카테고리가 존재하는 카테고리는 삭제할 수 없습니다");
        }
    }

    @Nested
    @DisplayName("순환 참조 검증")
    class ValidateCircularReference {

        @Test
        @DisplayName("실패 - 자기 자신을 부모로 설정")
        void validateCircularReference_SelfAsParent_Fail() {
            // given
            Category categoryA = createCategory(1L, "전자제품", null);

            // when & then
            assertThatThrownBy(() -> 
                categoryValidator.validateCircularReference(categoryA, categoryA))
                .isInstanceOf(CategoryException.CircularReference.class)
                .hasMessageContaining("자기 자신을 부모로 설정할 수 없습니다");
        }

        @Test
        @DisplayName("실패 - 직계 자식을 부모로 설정")
        void validateCircularReference_DirectChildAsParent_Fail() {
            // given: A→B 구조
            Category categoryA = createCategory(1L, "전자제품", null);
            Category categoryB = createCategory(2L, "스마트폰", categoryA);
            categoryA.getChildren().add(categoryB);

            // when & then - A의 부모를 B로 설정 시도
            assertThatThrownBy(() -> 
                categoryValidator.validateCircularReference(categoryA, categoryB))
                .isInstanceOf(CategoryException.CircularReference.class)
                .hasMessageContaining("순환 참조가 발생합니다");
        }

        @Test
        @DisplayName("실패 - 깊은 자손을 부모로 설정")
        void validateCircularReference_DeepDescendantAsParent_Fail() {
            // given: A→B→C→D 구조
            Category categoryA = createCategory(1L, "전자제품", null);
            Category categoryB = createCategory(2L, "스마트폰", categoryA);
            Category categoryC = createCategory(3L, "삼성", categoryB);
            Category categoryD = createCategory(4L, "갤럭시", categoryC);
            
            categoryA.getChildren().add(categoryB);
            categoryB.getChildren().add(categoryC);
            categoryC.getChildren().add(categoryD);

            // when & then - A의 부모를 D로 설정 시도
            assertThatThrownBy(() -> 
                categoryValidator.validateCircularReference(categoryA, categoryD))
                .isInstanceOf(CategoryException.CircularReference.class)
                .hasMessageContaining("순환 참조가 발생합니다");
        }

        @Test
        @DisplayName("성공 - 순환 참조가 아닌 정상 케이스")
        void validateCircularReference_NoCircular_Success() {
            // given: A→B, C→D 독립 구조
            Category categoryA = createCategory(1L, "전자제품", null);
            Category categoryB = createCategory(2L, "스마트폰", categoryA);
            Category categoryC = createCategory(3L, "패션", null);
            Category categoryD = createCategory(4L, "의류", categoryC);
            
            categoryA.getChildren().add(categoryB);
            categoryC.getChildren().add(categoryD);

            // when & then - B의 부모를 C로 설정 (순환 참조 아님)
            assertThatCode(() -> 
                categoryValidator.validateCircularReference(categoryB, categoryC))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("성공 - 부모를 null로 설정")
        void validateCircularReference_ParentAsNull_Success() {
            // given
            Category categoryA = createCategory(1L, "전자제품", null);

            // when & then - 부모를 null로 설정
            assertThatCode(() -> 
                categoryValidator.validateCircularReference(categoryA, null))
                .doesNotThrowAnyException();
        }
    }

    private Category createCategory(Long id, String name, Category parent) {
        Category category = new Category(name);
        setFieldValue(category, "id", id);
        if (parent != null) {
            setFieldValue(category, "parent", parent);
            setFieldValue(category, "depth", parent.getDepth() + 1);
        } else {
            setFieldValue(category, "depth", 0);
        }
        return category;
    }

    // TODO: service와 동일한 방식이라서 통합 필요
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