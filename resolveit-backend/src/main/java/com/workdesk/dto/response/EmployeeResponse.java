package com.workdesk.dto.response;

import com.workdesk.enums.Role;

/**
 * Employee response DTO omitting sensitive fields such as password hashes.
 */
public record EmployeeResponse(
        Long employeeId,
        String name,
        String email,
        Role role,
        Boolean active
) {
}
