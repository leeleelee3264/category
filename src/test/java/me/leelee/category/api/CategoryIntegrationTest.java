package me.leelee.category.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import me.leelee.category.domain.Category;
import me.leelee.category.dto.CategoryCreateRequest;
import me.leelee.category.dto.CategoryUpdateRequest;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// TODO: 통합 테스트에 input valid 체크까지 해야 할까?
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("Category 통합 테스트 (수정 제외)")
class CategoryIntegrationTest {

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
        @DisplayName("루트 카테고리가 아닌 카테고리 생성")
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

            

                CategoryCreateRequest childRequest = new CategoryCreateRequest("스마트폰", parentId);
                mockMvc.perform(post("/categories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(childRequest)))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.data.name").value("스마트폰"))
                        .andExpect(jsonPath("$.data.parentId").value(parentId));


            // DB 검증
            assertThat(categoryRepository.count()).isEqualTo(2);
            
            Category parent = categoryRepository.findById(parentId).orElseThrow();
            assertThat(parent.getChildren()).hasSize(1);
            assertThat(parent.getChildren().get(0).getName()).isEqualTo("스마트폰");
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
                    .andExpect(jsonPath("$.message").value("동일 위치에 '스마트폰' 카테고리가 이미 존재합니다."));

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
                    .andExpect(jsonPath("$.message").value("부모 카테고리와 동일한 '전자제품' 이름은 사용할 수 없습니다."));

            // DB 검증
            assertThat(categoryRepository.count()).isEqualTo(1); // 부모만 존재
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
        @DisplayName("루트 카테고리간 중복 이름으로 생성 시 실패")
        void createDuplicateRootCategoryName_Fail() throws Exception {
            // 첫 번째 루트 카테고리 생성
            CategoryCreateRequest firstRootRequest = new CategoryCreateRequest("전자제품", null);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(firstRootRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.name").value("전자제품"))
                    .andExpect(jsonPath("$.data.parentId").doesNotExist());

            // 동일한 이름으로 두 번째 루트 카테고리 생성 시도 - 실패해야 함
            CategoryCreateRequest duplicateRootRequest = new CategoryCreateRequest("전자제품", null);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(duplicateRootRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("동일 위치에 '전자제품' 카테고리가 이미 존재합니다."));

            // DB 검증 - 하나의 루트 카테고리만 존재해야 함
            assertThat(categoryRepository.count()).isEqualTo(1);
            
            // 생성된 루트 카테고리가 올바른지 확인
            Category savedRoot = categoryRepository.findAll().get(0);
            assertThat(savedRoot.getName()).isEqualTo("전자제품");
            assertThat(savedRoot.getParent()).isNull();
            assertThat(savedRoot.getDepth()).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("카테고리 조회 통합 테스트")
    class ReadCategoryIntegration {

        @Test
        @DisplayName("전체 카테고리 트리 조회")
        void getAllCategoriesAsTree() throws Exception {
            // given - 테스트 데이터 준비
            // 루트 카테고리 생성
            CategoryCreateRequest electronicsRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult electronicsResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(electronicsRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long electronicsId = objectMapper.readTree(electronicsResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest fashionRequest = new CategoryCreateRequest("패션", null);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(fashionRequest)))
                    .andExpect(status().isCreated());

            // 전자제품의 자식들 생성
            CategoryCreateRequest smartphoneRequest = new CategoryCreateRequest("스마트폰", electronicsId);
            MvcResult smartphoneResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(smartphoneRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long smartphoneId = objectMapper.readTree(smartphoneResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest laptopRequest = new CategoryCreateRequest("노트북", electronicsId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(laptopRequest)))
                    .andExpect(status().isCreated());

            // 스마트폰의 자식 생성
            CategoryCreateRequest samsungRequest = new CategoryCreateRequest("삼성", smartphoneId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(samsungRequest)))
                    .andExpect(status().isCreated());

            // when & then - 전체 트리 조회
            MvcResult treeResult = mockMvc.perform(get("/categories"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(2)) // 루트 카테고리 2개
                    .andReturn();

            // JSON 응답에서 전자제품과 패션의 인덱스 확인 (정렬에 따라 순서가 바뀔 수 있음)
            String treeResponse = treeResult.getResponse().getContentAsString();
            assertThat(treeResponse).contains("전자제품");
            assertThat(treeResponse).contains("패션");
            assertThat(treeResponse).contains("스마트폰");
            assertThat(treeResponse).contains("노트북");
            assertThat(treeResponse).contains("삼성");
        }

        @Test
        @DisplayName("빈 카테고리 목록 조회")
        void getAllCategoriesAsTree_Empty() throws Exception {
            // given - 데이터 없음

            // when & then
            mockMvc.perform(get("/categories"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("특정 카테고리와 하위 트리 조회")
        void getCategoryWithChildren() throws Exception {
            // given - 3단계 계층 구조 생성
            CategoryCreateRequest electronicsRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult electronicsResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(electronicsRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long electronicsId = objectMapper.readTree(electronicsResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest smartphoneRequest = new CategoryCreateRequest("스마트폰", electronicsId);
            MvcResult smartphoneResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(smartphoneRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long smartphoneId = objectMapper.readTree(smartphoneResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest samsungRequest = new CategoryCreateRequest("삼성", smartphoneId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(samsungRequest)))
                    .andExpect(status().isCreated());

            // when & then - 전자제품과 하위 트리 조회
            mockMvc.perform(get("/categories/" + electronicsId))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(electronicsId))
                    .andExpect(jsonPath("$.data.name").value("전자제품"))
                    .andExpect(jsonPath("$.data.parentId").doesNotExist())
                    .andExpect(jsonPath("$.data.children.length()").value(1))
                    // 스마트폰 검증
                    .andExpect(jsonPath("$.data.children[0].id").value(smartphoneId))
                    .andExpect(jsonPath("$.data.children[0].name").value("스마트폰"))
                    .andExpect(jsonPath("$.data.children[0].parentId").value(electronicsId))
                    .andExpect(jsonPath("$.data.children[0].children.length()").value(1))
                    // 삼성 검증
                    .andExpect(jsonPath("$.data.children[0].children[0].name").value("삼성"))
                    .andExpect(jsonPath("$.data.children[0].children[0].parentId").value(smartphoneId))
                    .andExpect(jsonPath("$.data.children[0].children[0].children.length()").value(0));
        }

        @Test
        @DisplayName("존재하지 않는 카테고리 조회 실패")
        void getCategoryWithChildren_NotFound() throws Exception {
            // when & then
            mockMvc.perform(get("/categories/999"))
                    .andDo(print())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("카테고리를 찾을 수 없습니다: 999"));
        }

    }

    @Nested
    @DisplayName("카테고리 삭제 통합 테스트")
    class DeleteCategoryIntegration {

        @Test
        @DisplayName("성공 - 말단 카테고리 삭제")
        void deleteCategory_LeafCategory_Success() throws Exception {
            // given - 계층 구조 생성
            CategoryCreateRequest electronicsRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult electronicsResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(electronicsRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long electronicsId = objectMapper.readTree(electronicsResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest smartphoneRequest = new CategoryCreateRequest("스마트폰", electronicsId);
            MvcResult smartphoneResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(smartphoneRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long smartphoneId = objectMapper.readTree(smartphoneResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // when - 말단 카테고리(스마트폰) 삭제
            mockMvc.perform(delete("/categories/" + smartphoneId))
                    .andDo(print())
                    .andExpect(status().isNoContent());

            // then - 삭제 후 트리 구조 확인
            mockMvc.perform(get("/categories"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(1))
                    .andExpect(jsonPath("$.data[0].name").value("전자제품"))
                    .andExpect(jsonPath("$.data[0].children.length()").value(0)); // 스마트폰 삭제됨
        }

        @Test
        @DisplayName("성공 - 자식 없는 루트 카테고리 삭제")
        void deleteCategory_RootCategoryWithoutChildren_Success() throws Exception {
            // given
            CategoryCreateRequest request = new CategoryCreateRequest("전자제품", null);
            MvcResult result = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryId = objectMapper.readTree(result.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // when
            mockMvc.perform(delete("/categories/" + categoryId))
                    .andDo(print())
                    .andExpect(status().isNoContent());

            // then - 빈 카테고리 목록 확인
            mockMvc.perform(get("/categories"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("실패 - 자식이 있는 카테고리 삭제 시도 (400 Bad Request)")
        void deleteCategory_CategoryWithChildren_Fail() throws Exception {
            // given - 부모-자식 구조 생성
            CategoryCreateRequest parentRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult parentResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parentRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long parentId = objectMapper.readTree(parentResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest childRequest = new CategoryCreateRequest("스마트폰", parentId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(childRequest)))
                    .andExpect(status().isCreated());

            // when & then - 자식이 있는 부모 삭제 시도
            mockMvc.perform(delete("/categories/" + parentId))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("하위 카테고리가 존재하는 카테고리는 삭제할 수 없습니다"));

            // then - 카테고리가 삭제되지 않았는지 확인
            mockMvc.perform(get("/categories/" + parentId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.name").value("전자제품"));
        }

        @Test
        @DisplayName("실패 - 존재하지 않는 카테고리 삭제 (404 Not Found)")
        void deleteCategory_NotFound_Fail() throws Exception {
            // when & then
            mockMvc.perform(delete("/categories/999"))
                    .andDo(print())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("카테고리를 찾을 수 없습니다: 999"));
        }

        @Test
        @DisplayName("삭제 후 트리 구조 정합성 확인")
        void deleteCategory_TreeStructureIntegrityAfterDeletion() throws Exception {
            // given - 복잡한 계층 구조 생성
            // 전자제품
            //   ├─ 스마트폰
            //   │    └─ 삼성
            //   └─ 노트북
            CategoryCreateRequest electronicsRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult electronicsResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(electronicsRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long electronicsId = objectMapper.readTree(electronicsResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest smartphoneRequest = new CategoryCreateRequest("스마트폰", electronicsId);
            MvcResult smartphoneResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(smartphoneRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long smartphoneId = objectMapper.readTree(smartphoneResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest samsungRequest = new CategoryCreateRequest("삼성", smartphoneId);
            MvcResult samsungResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(samsungRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long samsungId = objectMapper.readTree(samsungResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest laptopRequest = new CategoryCreateRequest("노트북", electronicsId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(laptopRequest)))
                    .andExpect(status().isCreated());

            // when - 말단 카테고리(삼성) 삭제
            mockMvc.perform(delete("/categories/" + samsungId))
                    .andExpect(status().isNoContent());

            // then - 삭제 후 트리 구조 확인
            mockMvc.perform(get("/categories"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(1)) // 전자제품만
                    .andExpect(jsonPath("$.data[0].children.length()").value(2)); // 스마트폰, 노트북

            // 스마트폰의 자식이 없어졌는지 확인
            mockMvc.perform(get("/categories/" + smartphoneId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.children.length()").value(0));
        }
    }

}