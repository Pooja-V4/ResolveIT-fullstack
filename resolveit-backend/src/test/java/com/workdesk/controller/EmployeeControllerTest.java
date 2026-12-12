package com.workdesk.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.request.CreateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRoleRequest;
import com.workdesk.dto.request.UpdateEmployeeStatusRequest;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.enums.Role;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.service.EmployeeService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = EmployeeController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EmployeeService employeeService;

    @Test
    void createEmployee_shouldValidatePayloadAndReturnCreated() throws Exception {
        CreateEmployeeRequest valid = new CreateEmployeeRequest(
                "Rohan Verma", "rohan@workdesk.com", Role.EMPLOYEE, true, "TempPass123!");
        when(employeeService.createEmployee(any(CreateEmployeeRequest.class)))
                .thenReturn(new EmployeeResponse(3L, "Rohan Verma", "rohan@workdesk.com", Role.EMPLOYEE, true));

        mockMvc.perform(post("/api/v1/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeId").value(3))
                .andExpect(jsonPath("$.email").value("rohan@workdesk.com"));

        CreateEmployeeRequest invalid = new CreateEmployeeRequest("  ", "not-an-email", null, true, "123");
        mockMvc.perform(post("/api/v1/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationDetails.name").exists())
                .andExpect(jsonPath("$.validationDetails.email").exists())
                .andExpect(jsonPath("$.validationDetails.role").exists())
                .andExpect(jsonPath("$.validationDetails.password").exists());

        verify(employeeService, never()).createEmployee(eq(invalid));
    }

    @Test
    void getAndUpdateAndDeleteEmployee_shouldEnforcePathIdValidation() throws Exception {
        when(employeeService.getAllEmployees(null, null)).thenReturn(List.of(
                new EmployeeResponse(1L, "Aarav Sharma", "aarav@workdesk.com", Role.ADMIN, true)
        ));
        when(employeeService.updateEmployee(eq(3L), any(UpdateEmployeeRequest.class)))
                .thenReturn(new EmployeeResponse(3L, "Rohan Verma", "rohan@workdesk.com", Role.SUPPORT_AGENT, true));
        when(employeeService.updateEmployeeRole(eq(3L), any(UpdateEmployeeRoleRequest.class)))
                .thenReturn(new EmployeeResponse(3L, "Rohan Verma", "rohan@workdesk.com", Role.SUPPORT_AGENT, true));
        when(employeeService.updateEmployeeStatus(eq(3L), any(UpdateEmployeeStatusRequest.class)))
                .thenReturn(new EmployeeResponse(3L, "Rohan Verma", "rohan@workdesk.com", Role.SUPPORT_AGENT, false));

        mockMvc.perform(get("/api/v1/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeId").value(1));

        mockMvc.perform(get("/api/v1/employees/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed for request parameters"));

        mockMvc.perform(put("/api/v1/employees/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateEmployeeRequest("Rohan Verma", "rohan@workdesk.com", Role.SUPPORT_AGENT, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SUPPORT_AGENT"));

        mockMvc.perform(patch("/api/v1/employees/3/role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateEmployeeRoleRequest(Role.SUPPORT_AGENT))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/employees/3/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateEmployeeStatusRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(delete("/api/v1/employees/3"))
                .andExpect(status().isNoContent());

        verify(employeeService).deleteEmployee(3L);
    }
}
