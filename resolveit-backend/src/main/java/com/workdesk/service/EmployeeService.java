package com.workdesk.service;

import com.workdesk.dto.request.CreateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRoleRequest;
import com.workdesk.dto.request.UpdateEmployeeStatusRequest;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.enums.Role;

import java.util.List;

/**
 * Service interface for employee administration and profile retrieval.
 */
public interface EmployeeService {

    List<EmployeeResponse> getAllEmployees(Role role, Boolean active);

    EmployeeResponse getEmployeeById(Long employeeId);

    EmployeeResponse createEmployee(CreateEmployeeRequest request);

    EmployeeResponse updateEmployee(Long employeeId, UpdateEmployeeRequest request);

    EmployeeResponse updateEmployeeRole(Long employeeId, UpdateEmployeeRoleRequest request);

    EmployeeResponse updateEmployeeStatus(Long employeeId, UpdateEmployeeStatusRequest request);

    void deleteEmployee(Long employeeId);
}
