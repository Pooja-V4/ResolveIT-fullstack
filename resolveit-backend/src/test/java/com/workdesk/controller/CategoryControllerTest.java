package com.workdesk.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.request.CategoryRequest;
import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.service.LookupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = CategoryController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private LookupService lookupService;

    @Test
    void getAllCategories_shouldReturnCategories() throws Exception {
        when(lookupService.getAllCategories()).thenReturn(List.of(
                new CategoryResponse(1L, "HARDWARE"),
                new CategoryResponse(2L, "SOFTWARE")
        ));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryName").value("HARDWARE"))
                .andExpect(jsonPath("$[1].categoryName").value("SOFTWARE"));
    }

    @Test
    void createCategory_shouldReturnCreated() throws Exception {
        CategoryRequest request = new CategoryRequest("SECURITY");
        when(lookupService.createCategory(any(CategoryRequest.class)))
                .thenReturn(new CategoryResponse(5L, "SECURITY"));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryId").value(5))
                .andExpect(jsonPath("$.categoryName").value("SECURITY"));
    }

    @Test
    void createCategory_shouldReturnBadRequestWhenBlank() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest("   "))))
                .andExpect(status().isBadRequest());

        verify(lookupService, never()).createCategory(any());
    }

    @Test
    void updateAndDeleteCategory_shouldReturnExpectedStatuses() throws Exception {
        when(lookupService.updateCategory(eq(5L), any(CategoryRequest.class)))
                .thenReturn(new CategoryResponse(5L, "IT_SECURITY"));

        mockMvc.perform(put("/api/v1/categories/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest("IT_SECURITY"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryName").value("IT_SECURITY"));

        mockMvc.perform(delete("/api/v1/categories/5"))
                .andExpect(status().isNoContent());

        verify(lookupService).deleteCategory(5L);
    }
}
