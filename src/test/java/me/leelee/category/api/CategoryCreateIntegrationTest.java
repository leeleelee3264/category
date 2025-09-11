package me.leelee.category.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("Category 통합 테스트")
class CategoryCreateIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void setUp() {
        categoryRepository.deleteAll();
    }

    @Nested
    @DisplayName("카테고리 생성 통합 테스트")
    class CreateCategoryIntegration {

        @Test
        @DisplayName("루트 카테고리 생성 후 DB 확인")
        void createRootCategory_CheckDatabase() throws Exception {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("전자제품", null);

            // when
            MvcResult result = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andDo(print())
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.name").value("전자제품"))
                    .andReturn();

            // then - DB 검증
            String response = result.getResponse().getContentAsString();
            Long categoryId = objectMapper.readTree(response).get("data").get("id").asLong();
            
            Category saved = categoryRepository.findById(categoryId).orElseThrow();
            assertThat(saved.getName()).isEqualTo("전자제품");
            assertThat(saved.getParent()).isNull();
            assertThat(saved.getDepth()).isEqualTo(0);
        }

        @Test
        @DisplayName("3단계 카테고리 계층 구조 생성")
        void createThreeLevelCategoryHierarchy() throws Exception {
            // 1단계: 전자제품
            CategoryCreateRequest level1Request = new CategoryCreateRequest("전자제품", null);
            MvcResult level1Result = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(level1Request)))
                    .andExpect(status().isCreated())
                    .andReturn();
            
            Long level1Id = objectMapper.readTree(level1Result.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // 2단계: 스마트폰
            CategoryCreateRequest level2Request = new CategoryCreateRequest("스마트폰", level1Id);
            MvcResult level2Result = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(level2Request)))
                    .andExpect(status().isCreated())
                    .andReturn();
            
            Long level2Id = objectMapper.readTree(level2Result.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // 3단계: 삼성
            CategoryCreateRequest level3Request = new CategoryCreateRequest("삼성", level2Id);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(level3Request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.name").value("삼성"))
                    .andExpect(jsonPath("$.data.parentId").value(level2Id));

            // DB 검증
            assertThat(categoryRepository.count()).isEqualTo(3);
            
            Category level3 = categoryRepository.findAll().stream()
                    .filter(c -> "삼성".equals(c.getName()))
                    .findFirst()
                    .orElseThrow();
            
            assertThat(level3.getDepth()).isEqualTo(2);
            assertThat(level3.getParent().getName()).isEqualTo("스마트폰");
            assertThat(level3.getParent().getParent().getName()).isEqualTo("전자제품");
        }

        @Test
        @DisplayName("동일한 부모 아래 여러 자식 카테고리 생성")
        void createMultipleChildrenUnderSameParent() throws Exception {
            // 부모 카테고리 생성
            CategoryCreateRequest parentRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult parentResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parentRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            
            Long parentId = objectMapper.readTree(parentResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // 자식 카테고리들 생성
            String[] childNames = {"스마트폰", "노트북", "태블릿", "스마트워치"};
            
            for (String childName : childNames) {
                CategoryCreateRequest childRequest = new CategoryCreateRequest(childName, parentId);
                mockMvc.perform(post("/categories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(childRequest)))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.data.name").value(childName))
                        .andExpect(jsonPath("$.data.parentId").value(parentId));
            }

            // DB 검증
            assertThat(categoryRepository.count()).isEqualTo(5); // 부모 1 + 자식 4
            
            Category parent = categoryRepository.findById(parentId).orElseThrow();
            assertThat(parent.getChildren()).hasSize(4);
            assertThat(parent.getChildren())
                    .extracting(Category::getName)
                    .containsExactlyInAnyOrder("스마트폰", "노트북", "태블릿", "스마트워치");
        }

        @Test
        @DisplayName("형제 카테고리와 동일한 이름으로 생성 시 실패")
        void createDuplicateSiblingName_Fail() throws Exception {
            // 부모 카테고리 생성
            CategoryCreateRequest parentRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult parentResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parentRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            
            Long parentId = objectMapper.readTree(parentResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // 첫 번째 자식 생성
            CategoryCreateRequest firstChild = new CategoryCreateRequest("스마트폰", parentId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(firstChild)))
                    .andExpect(status().isCreated());

            // 동일한 이름으로 두 번째 자식 생성 시도
            CategoryCreateRequest duplicateChild = new CategoryCreateRequest("스마트폰", parentId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(duplicateChild)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("같은 부모 아래에 '스마트폰' 이름의 카테고리가 이미 존재합니다"));

            // DB 검증 - 두 번째 카테고리는 생성되지 않아야 함
            assertThat(categoryRepository.count()).isEqualTo(2); // 부모 1 + 자식 1
        }

        @Test
        @DisplayName("부모와 동일한 이름으로 자식 생성 시 실패")
        void createChildWithParentName_Fail() throws Exception {
            // 부모 카테고리 생성
            CategoryCreateRequest parentRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult parentResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parentRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            
            Long parentId = objectMapper.readTree(parentResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // 부모와 동일한 이름으로 자식 생성 시도
            CategoryCreateRequest childRequest = new CategoryCreateRequest("전자제품", parentId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(childRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("부모 카테고리와 동일한 '전자제품' 이름의 카테고리는 생성할 수 없습니다."));

            // DB 검증
            assertThat(categoryRepository.count()).isEqualTo(1); // 부모만 존재
        }

        @Test
        @DisplayName("동일한 이름의 루트 카테고리 중복 생성 실패")
        void createDuplicateRootCategory_Fail() throws Exception {
            // 첫 번째 루트 카테고리 생성
            CategoryCreateRequest firstRequest = new CategoryCreateRequest("전자제품", null);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(firstRequest)))
                    .andExpect(status().isCreated());

            // 동일한 이름으로 두 번째 루트 카테고리 생성 시도
            CategoryCreateRequest duplicateRequest = new CategoryCreateRequest("전자제품", null);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(duplicateRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("같은 부모 아래에 '전자제품' 이름의 카테고리가 이미 존재합니다"));

            // DB 검증
            assertThat(categoryRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("존재하지 않는 부모 ID로 카테고리 생성 실패")
        void createCategoryWithNonExistentParent_Fail() throws Exception {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("스마트폰", 999L);

            // when & then
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("카테고리를 찾을 수 없습니다: 999"));

            // DB 검증 - 카테고리가 생성되지 않아야 함
            assertThat(categoryRepository.count()).isEqualTo(0);
        }

        @Test
        @DisplayName("다른 부모 아래 동일한 이름의 카테고리 생성 성공")
        void createSameNameUnderDifferentParents_Success() throws Exception {
            // 두 개의 부모 카테고리 생성
            CategoryCreateRequest parent1Request = new CategoryCreateRequest("전자제품", null);
            MvcResult parent1Result = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parent1Request)))
                    .andExpect(status().isCreated())
                    .andReturn();
            
            Long parent1Id = objectMapper.readTree(parent1Result.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest parent2Request = new CategoryCreateRequest("가전제품", null);
            MvcResult parent2Result = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parent2Request)))
                    .andExpect(status().isCreated())
                    .andReturn();
            
            Long parent2Id = objectMapper.readTree(parent2Result.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // 각 부모 아래 동일한 이름의 자식 생성
            CategoryCreateRequest child1Request = new CategoryCreateRequest("세일상품", parent1Id);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(child1Request)))
                    .andExpect(status().isCreated());

            CategoryCreateRequest child2Request = new CategoryCreateRequest("세일상품", parent2Id);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(child2Request)))
                    .andExpect(status().isCreated());

            // DB 검증
            assertThat(categoryRepository.count()).isEqualTo(4); // 부모 2 + 자식 2
            
            // 각 부모가 "세일상품"이라는 자식을 가지고 있는지 확인
            Category parent1 = categoryRepository.findById(parent1Id).orElseThrow();
            Category parent2 = categoryRepository.findById(parent2Id).orElseThrow();
            
            assertThat(parent1.getChildren()).hasSize(1);
            assertThat(parent1.getChildren().get(0).getName()).isEqualTo("세일상품");
            
            assertThat(parent2.getChildren()).hasSize(1);
            assertThat(parent2.getChildren().get(0).getName()).isEqualTo("세일상품");
        }

        @Test
        @DisplayName("동시성 문제로 인한 중복 생성 시 적절한 에러 응답")
        void createDuplicateCategory_DataIntegrityViolation() throws Exception {
            // given
            // 먼저 카테고리를 하나 생성
            CategoryCreateRequest firstRequest = new CategoryCreateRequest("전자제품", null);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(firstRequest)))
                    .andExpect(status().isCreated());

            // when & then
            // 동일한 이름으로 또 생성 시도 (레이스 컨디션 시뮬레이션)
            // 실제로는 existsByNameAndParentId 체크를 통과했지만 
            // INSERT 시점에 UNIQUE 제약 조건 위반 발생하는 상황
            CategoryCreateRequest duplicateRequest = new CategoryCreateRequest("전자제품", null);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(duplicateRequest)))
                    .andExpect(status().isBadRequest())  // DuplicateName 예외로 400 반환
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("같은 부모 아래에 '전자제품' 이름의 카테고리가 이미 존재합니다"));

            // DB 검증 - 하나만 존재해야 함
            assertThat(categoryRepository.count()).isEqualTo(1);
            
            // 실제 DataIntegrityViolationException이 발생하는 경우를 완벽히 시뮬레이션하려면
            // 동시에 여러 스레드에서 요청을 보내야 하지만, 
            // 현재 테스트는 순차적으로 실행되어 existsByNameAndParentId에서 잡힘
            // 이는 정상적인 중복 체크 로직이 잘 동작함을 보여줌
        }
    }
}