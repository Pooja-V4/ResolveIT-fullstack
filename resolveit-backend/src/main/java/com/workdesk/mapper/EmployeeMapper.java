package com.workdesk.mapper;

import com.workdesk.dto.request.CreateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRequest;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.dto.response.EmployeeSummaryResponse;
import com.workdesk.entity.Employee;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Employee} entities to DTOs and applies validated request updates.
 */
@Component
public class EmployeeMapper {

    public EmployeeResponse toResponse(Employee employee) {
        if (employee == null) {
            return null;
        }
        return new EmployeeResponse(
                employee.getEmployeeId(),
                employee.getName(),
                employee.getEmail(),
                employee.getRole(),
                employee.getActive()
        );
    }

    public EmployeeSummaryResponse toSummary(Employee employee) {
        if (employee == null) {
            return null;
        }
        return new EmployeeSummaryResponse(
                employee.getEmployeeId(),
                employee.getName(),
                employee.getEmail(),
                employee.getRole()
        );
    }

    public Employee toEntity(CreateEmployeeRequest request) {
        if (request == null) {
            return null;
        }
        Boolean isActive = request.active() != null ? request.active() : Boolean.TRUE;
        return new Employee(
                request.name().trim(),
                request.email().trim().toLowerCase(),
                request.role(),
                isActive
        );
    }

    public void updateEntity(UpdateEmployeeRequest request, Employee target) {
        if (request == null || target == null) {
            return;
        }
        target.setName(request.name().trim());
        target.setEmail(request.email().trim().toLowerCase());
        target.setRole(request.role());
        target.setActive(request.active());
    }
}
