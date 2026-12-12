package com.workdesk.dto.request;

import com.workdesk.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Administrative request payload for updating an employee's profile, role, and active status.
 */
public record UpdateEmployeeRequest(
        @NotBlank(message = "Employee name is required")
        @Size(max = 100, message = "Employee name must not exceed 100 characters")
        String name,

        @NotBlank(message = "Employee email is required")
        @Email(message = "Employee email must be valid")
        @Size(max = 150, message = "Employee email must not exceed 150 characters")
        String email,

        @NotNull(message = "Employee role is required")
        Role role,

        @NotNull(message = "Activation status is required")
        Boolean active
) {
}
