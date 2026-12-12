package com.workdesk.dto.request;

import com.workdesk.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Administrative request payload for creating an employee record.
 */
public record CreateEmployeeRequest(
        @NotBlank(message = "Employee name is required")
        @Size(max = 100, message = "Employee name must not exceed 100 characters")
        String name,

        @NotBlank(message = "Employee email is required")
        @Email(message = "Employee email must be valid")
        @Size(max = 150, message = "Employee email must not exceed 150 characters")
        String email,

        @NotNull(message = "Employee role is required")
        Role role,

        Boolean active,

        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password
) {
    public CreateEmployeeRequest(String name, String email, Role role, Boolean active) {
        this(name, email, role, active, null);
    }
}
