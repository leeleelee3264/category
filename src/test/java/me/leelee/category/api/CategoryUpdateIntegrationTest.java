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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("Category 수정 테스트")
class CategoryUpdateIntegrationTest {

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
    @DisplayName("카테고리 수정 통합 테스트")
    class UpdateCategoryIntegration {

        @Test
        @DisplayName("성공 - 이름만 변경")
        void updateCategory_NameOnly_Success() throws Exception {
            // given - 카테고리 생성
            CategoryCreateRequest createRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult createResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            
            Long categoryId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest("디지털기기", 999L, false);

            // when
            mockMvc.perform(patch("/categories/" + categoryId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(categoryId))
                    .andExpect(jsonPath("$.data.name").value("디지털기기"))
                    .andExpect(jsonPath("$.data.parentId").doesNotExist());

            // then - DB 검증
            Category saved = categoryRepository.findById(categoryId).orElseThrow();
            assertThat(saved.getName()).isEqualTo("디지털기기");
            assertThat(saved.getParent()).isNull();
            assertThat(saved.getDepth()).isEqualTo(0);
        }

        @Test
        @DisplayName("성공 - 부모 변경 (자식을 루트로 이동)")
        void updateCategory_MoveChildToRoot_Success() throws Exception {
            // given - 부모-자식 관계 생성
            CategoryCreateRequest parentRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult parentResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parentRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long parentId = objectMapper.readTree(parentResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest childRequest = new CategoryCreateRequest("스마트폰", parentId);
            MvcResult childResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(childRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long childId = objectMapper.readTree(childResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest(null, null, true);

            // when - 자식을 루트로 이동
            mockMvc.perform(patch("/categories/" + childId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(childId))
                    .andExpect(jsonPath("$.data.name").value("스마트폰"))
                    .andExpect(jsonPath("$.data.parentId").doesNotExist());

            // then - DB 검증
            Category movedChild = categoryRepository.findById(childId).orElseThrow();
            assertThat(movedChild.getName()).isEqualTo("스마트폰");
            assertThat(movedChild.getParent()).isNull();
            assertThat(movedChild.getDepth()).isEqualTo(0);

            // 기존 부모의 자식 목록에서 제거되었는지 확인
            Category parent = categoryRepository.findById(parentId).orElseThrow();
            assertThat(parent.getChildren()).isEmpty();
        }

        @Test
        @DisplayName("성공 - 이름과 부모 동시 변경")
        void updateCategory_NameAndParentChange_Success() throws Exception {
            // given - A→B, C 구조 생성
            CategoryCreateRequest categoryARequest = new CategoryCreateRequest("전자제품", null);
            MvcResult categoryAResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryARequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryAId = objectMapper.readTree(categoryAResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest categoryBRequest = new CategoryCreateRequest("스마트폰", categoryAId);
            MvcResult categoryBResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryBRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryBId = objectMapper.readTree(categoryBResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest categoryCRequest = new CategoryCreateRequest("컴퓨터", null);
            MvcResult categoryCResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryCRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryCId = objectMapper.readTree(categoryCResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest("모바일기기", categoryCId, true);

            // when - B를 C의 자식으로 이동하면서 이름 변경
            mockMvc.perform(patch("/categories/" + categoryBId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(categoryBId))
                    .andExpect(jsonPath("$.data.name").value("모바일기기"))
                    .andExpect(jsonPath("$.data.parentId").value(categoryCId));

            // then - DB 검증
            Category movedCategory = categoryRepository.findById(categoryBId).orElseThrow();
            assertThat(movedCategory.getName()).isEqualTo("모바일기기");
            assertThat(movedCategory.getParent().getId()).isEqualTo(categoryCId);
            assertThat(movedCategory.getDepth()).isEqualTo(1);

            // 새로운 부모의 자식 목록에 추가되었는지 확인
            Category newParent = categoryRepository.findById(categoryCId).orElseThrow();
            assertThat(newParent.getChildren()).hasSize(1);
            assertThat(newParent.getChildren().get(0).getName()).isEqualTo("모바일기기");
        }

        @Test
        @DisplayName("실패 - 존재하지 않는 카테고리 수정")
        void updateCategory_NotFound_Fail() throws Exception {
            // given
            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest("새이름", null, false);

            // when & then
            mockMvc.perform(patch("/categories/999")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("카테고리를 찾을 수 없습니다: 999"));
        }

        @Test
        @DisplayName("실패 - 부모 변경 시 새 위치에 동일한 이름 존재")
        void updateCategory_DuplicateNameInNewLocation_Fail() throws Exception {
            // given - A, B→C, B→D 구조 생성 (B 아래에 C, D가 있음)
            CategoryCreateRequest categoryARequest = new CategoryCreateRequest("전자제품", null);
            MvcResult categoryAResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryARequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryAId = objectMapper.readTree(categoryAResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest categoryBRequest = new CategoryCreateRequest("모바일", null);
            MvcResult categoryBResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryBRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryBId = objectMapper.readTree(categoryBResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            // A 아래에 "스마트폰" 생성
            CategoryCreateRequest smartphoneARequest = new CategoryCreateRequest("스마트폰", categoryAId);
            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(smartphoneARequest)))
                    .andExpect(status().isCreated());

            // B 아래에 "스마트폰" 생성
            CategoryCreateRequest smartphoneBRequest = new CategoryCreateRequest("스마트폰", categoryBId);
            MvcResult smartphoneBResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(smartphoneBRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long smartphoneBId = objectMapper.readTree(smartphoneBResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest(null, categoryAId, true);

            // when - B의 "스마트폰"을 A로 이동 시도 (A에 이미 "스마트폰" 존재)
            mockMvc.perform(patch("/categories/" + smartphoneBId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("동일 위치에 '스마트폰' 카테고리가 이미 존재합니다."));

            // then - DB 검증 (변경되지 않아야 함)
            Category unchangedCategory = categoryRepository.findById(smartphoneBId).orElseThrow();
            assertThat(unchangedCategory.getParent().getId()).isEqualTo(categoryBId); // 원래 부모 유지
        }

        @Test
        @DisplayName("실패 - 순환 참조 발생")
        void updateCategory_CircularReference_Fail() throws Exception {
            // given - A→B→C 구조 생성
            CategoryCreateRequest categoryARequest = new CategoryCreateRequest("전자제품", null);
            MvcResult categoryAResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryARequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryAId = objectMapper.readTree(categoryAResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest categoryBRequest = new CategoryCreateRequest("스마트폰", categoryAId);
            MvcResult categoryBResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryBRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryBId = objectMapper.readTree(categoryBResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest categoryCRequest = new CategoryCreateRequest("삼성", categoryBId);
            MvcResult categoryCResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryCRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryCId = objectMapper.readTree(categoryCResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest(null, categoryCId, true);

            // when - A의 부모를 C로 설정 시도 (A→B→C이므로 순환 참조)
            mockMvc.perform(patch("/categories/" + categoryAId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("순환 참조가 발생합니다."));

            // then - DB 검증 (변경되지 않아야 함)
            Category unchangedCategory = categoryRepository.findById(categoryAId).orElseThrow();
            assertThat(unchangedCategory.getParent()).isNull(); // 원래대로 루트 카테고리 유지
        }

        @Test
        @DisplayName("성공 - 부모만 변경 (이름 유지)")
        void updateCategory_OnlyParentChange_Success() throws Exception {
            // given - 3개의 카테고리 생성 (A, B→A, C)
            CategoryCreateRequest categoryARequest = new CategoryCreateRequest("전자제품", null);
            MvcResult categoryAResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryARequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryAId = objectMapper.readTree(categoryAResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest categoryBRequest = new CategoryCreateRequest("스마트폰", categoryAId);
            MvcResult categoryBResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryBRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryBId = objectMapper.readTree(categoryBResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest categoryCRequest = new CategoryCreateRequest("가전제품", null);
            MvcResult categoryCResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(categoryCRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long categoryCId = objectMapper.readTree(categoryCResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest(null, categoryCId, true);

            // when - B의 부모를 A에서 C로 변경 (이름은 유지)
            mockMvc.perform(patch("/categories/" + categoryBId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(categoryBId))
                    .andExpect(jsonPath("$.data.name").value("스마트폰"))  // 이름 유지
                    .andExpect(jsonPath("$.data.parentId").value(categoryCId))
                    .andExpect(jsonPath("$.data.depth").value(1));
            
            // then - DB 상태 확인
            Category movedCategory = categoryRepository.findById(categoryBId).orElseThrow();
            assertThat(movedCategory.getName()).isEqualTo("스마트폰");  // 이름 유지
            assertThat(movedCategory.getParent().getId()).isEqualTo(categoryCId);  // 새 부모
            assertThat(movedCategory.getDepth()).isEqualTo(1);
            
            // 기존 부모 A의 자식 목록에서 제거되었는지 확인
            Category oldParent = categoryRepository.findById(categoryAId).orElseThrow();
            assertThat(oldParent.getChildren()).isEmpty();
            
            // 새 부모 C의 자식 목록에 추가되었는지 확인
            Category newParent = categoryRepository.findById(categoryCId).orElseThrow();
            assertThat(newParent.getChildren()).hasSize(1);
            assertThat(newParent.getChildren().get(0).getName()).isEqualTo("스마트폰");
        }

        @Test
        @DisplayName("성공 - 루트를 자식으로 이동")
        void updateCategory_RootToChild_Success() throws Exception {
            // given - 2개의 루트 카테고리 생성
            CategoryCreateRequest rootRequest = new CategoryCreateRequest("스마트폰", null);
            MvcResult rootResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(rootRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long rootId = objectMapper.readTree(rootResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest parentRequest = new CategoryCreateRequest("전자제품", null);
            MvcResult parentResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parentRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long parentId = objectMapper.readTree(parentResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest("모바일기기", parentId, true);

            // when - 루트 카테고리를 다른 카테고리의 자식으로 이동
            mockMvc.perform(patch("/categories/" + rootId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(rootId))
                    .andExpect(jsonPath("$.data.name").value("모바일기기"))
                    .andExpect(jsonPath("$.data.parentId").value(parentId))
                    .andExpect(jsonPath("$.data.depth").value(1));
            
            // then - DB 상태 확인
            Category movedCategory = categoryRepository.findById(rootId).orElseThrow();
            assertThat(movedCategory.getName()).isEqualTo("모바일기기");
            assertThat(movedCategory.getParent().getId()).isEqualTo(parentId);
            assertThat(movedCategory.getDepth()).isEqualTo(1);
            
            // 새 부모의 자식 목록에 추가되었는지 확인
            Category parent = categoryRepository.findById(parentId).orElseThrow();
            assertThat(parent.getChildren()).hasSize(1);
            assertThat(parent.getChildren().get(0).getName()).isEqualTo("모바일기기");
        }

        @Test
        @DisplayName("성공 - changeParent=false일 때 parentId 무시")
        void updateCategory_IgnoreParentIdWhenChangeFalse_Success() throws Exception {
            // given - 부모-자식 관계 생성
            CategoryCreateRequest parent1Request = new CategoryCreateRequest("전자제품", null);
            MvcResult parent1Result = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parent1Request)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long parent1Id = objectMapper.readTree(parent1Result.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest childRequest = new CategoryCreateRequest("스마트폰", parent1Id);
            MvcResult childResult = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(childRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long childId = objectMapper.readTree(childResult.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryCreateRequest parent2Request = new CategoryCreateRequest("가전제품", null);
            MvcResult parent2Result = mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(parent2Request)))
                    .andExpect(status().isCreated())
                    .andReturn();
            Long parent2Id = objectMapper.readTree(parent2Result.getResponse().getContentAsString())
                    .get("data").get("id").asLong();

            CategoryUpdateRequest updateRequest = new CategoryUpdateRequest(
                    "모바일기기",
                    parent2Id,  // parent2로 변경 시도하지만
                    false  // changeParent=false이므로 무시되어야 함
            );

            // when - 이름만 변경하고 부모는 그대로 유지
            mockMvc.perform(patch("/categories/" + childId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(childId))
                    .andExpect(jsonPath("$.data.name").value("모바일기기"))
                    .andExpect(jsonPath("$.data.parentId").value(parent1Id))  // parent1 유지
                    .andExpect(jsonPath("$.data.depth").value(1));
            
            // then - DB 상태 확인 - 부모가 변경되지 않았는지 확인
            Category updatedCategory = categoryRepository.findById(childId).orElseThrow();
            assertThat(updatedCategory.getParent().getId()).isEqualTo(parent1Id);  // parent1 유지
            assertThat(updatedCategory.getName()).isEqualTo("모바일기기");  // 이름만 변경
            
            // parent1의 자식으로 여전히 남아있는지 확인
            Category parent1 = categoryRepository.findById(parent1Id).orElseThrow();
            assertThat(parent1.getChildren()).hasSize(1);
            assertThat(parent1.getChildren().get(0).getName()).isEqualTo("모바일기기");
            
            // parent2의 자식 목록은 비어있어야 함
            Category parent2 = categoryRepository.findById(parent2Id).orElseThrow();
            assertThat(parent2.getChildren()).isEmpty();
        }
    }
}