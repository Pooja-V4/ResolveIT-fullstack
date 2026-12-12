package com.workdesk.dto.request;

import com.workdesk.enums.Role;
import jakarta.validation.constraints.NotNull;

/**
 * Administrative request payload for changing an employee's role.
 */
public record UpdateEmployeeRoleRequest(
        @NotNull(message = "Role is required")
        Role role
) {
}
