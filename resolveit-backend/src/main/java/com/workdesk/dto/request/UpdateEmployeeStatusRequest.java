package com.workdesk.dto.request;

import jakarta.validation.constraints.NotNull;

/**
 * Administrative request payload for activating or deactivating an employee.
 */
public record UpdateEmployeeStatusRequest(
        @NotNull(message = "Active status is required")
        Boolean active
) {
}
