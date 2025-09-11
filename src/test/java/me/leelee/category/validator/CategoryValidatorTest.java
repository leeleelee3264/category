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
        parentCategory = createCategory(1L, "전자제품", null);
    }

    @Nested
    @DisplayName("부모와 같은 이름 검증")
    class ValidateNameNotSameAsParent {

        @Test
        @DisplayName("성공 - 부모가 null일 때 (루트 카테고리)")
        void validateNameUniqueness_ParentIsNull_Success() {
            // given & when & then
            assertThatCode(() -> 
                categoryValidator.validateNameUniqueness("전자제품", null, null))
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
                categoryValidator.validateNameUniqueness("스마트폰", 1L, parentCategory))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("실패 - 부모와 같은 이름")
        void validateNameUniqueness_SameAsParent_Fail() {
            // given & when & then
            assertThatThrownBy(() -> 
                categoryValidator.validateNameUniqueness("전자제품", 1L, parentCategory))
                .isInstanceOf(CategoryException.DuplicateName.class)
                .hasMessageContaining("부모 카테고리와 동일한 '전자제품' 이름은 사용할 수 없습니다");
        }
    }

    @Nested
    @DisplayName("형제간 같은 이름 검증")
    class ValidateNameUniquenessAmongSiblings {

        @Test
        @DisplayName("성공 - 같은 부모 아래 중복 이름 없음")
        void validateNameUniqueness_NoSiblingDuplicate_Success() {
            // given
            given(categoryRepository.existsByNameAndParentId("스마트폰", 1L))
                    .willReturn(false);

            // when & then
            assertThatCode(() -> 
                categoryValidator.validateNameUniqueness("스마트폰", 1L, parentCategory))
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
                categoryValidator.validateNameUniqueness("스마트폰", 1L, parentCategory))
                .isInstanceOf(CategoryException.DuplicateName.class)
                .hasMessageContaining("동일 위치에 '스마트폰' 카테고리가 이미 존재합니다");
        }
    }

    @Nested
    @DisplayName("루트 카테고리간 중복 검증")
    class ValidateRootCategoryUniqueness {

        @Test
        @DisplayName("성공 - 루트 카테고리간 중복 없음")
        void validateNameUniqueness_NoRootDuplicate_Success() {
            // given
            given(categoryRepository.existsByNameAndParentId("전자제품", null))
                    .willReturn(false);

            // when & then
            assertThatCode(() -> 
                categoryValidator.validateNameUniqueness("전자제품", null, null))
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
                categoryValidator.validateNameUniqueness("전자제품", null, null))
                .isInstanceOf(CategoryException.DuplicateName.class)
                .hasMessageContaining("동일 위치에 '전자제품' 카테고리가 이미 존재합니다");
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
                categoryValidator.validateNameUniqueness("커버", 2L, otherParent))
                .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("실패 - 부모와 같은 이름이면서 형제와도 중복")
        void validateNameUniqueness_BothParentAndSiblingDuplicate_Fail() {
            // given - 부모와 같은 이름이므로 Repository 체크까지 가지 않음
            
            // when & then - 부모 검증에서 먼저 실패
            assertThatThrownBy(() -> 
                categoryValidator.validateNameUniqueness("전자제품", 1L, parentCategory))
                .isInstanceOf(CategoryException.DuplicateName.class)
                .hasMessageContaining("부모 카테고리와 동일한");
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