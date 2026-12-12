package com.workdesk.dto.response;

import com.workdesk.enums.Role;

/**
 * Compact employee representation embedded inside ticket and history responses.
 */
public record EmployeeSummaryResponse(
        Long employeeId,
        String name,
        String email,
        Role role
) {
}
