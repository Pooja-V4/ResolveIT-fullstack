package com.workdesk.controller;

import com.workdesk.dto.request.CreateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRoleRequest;
import com.workdesk.dto.request.UpdateEmployeeStatusRequest;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.enums.Role;
import com.workdesk.exception.ErrorResponse;
import com.workdesk.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller exposing employee management endpoints under {@code /api/v1/employees}.
 */
@RestController
@RequestMapping("/api/v1/employees")
@Validated
@Tag(name = "Employees", description = "Employee directory, role administration, and activation status endpoints")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @Operation(summary = "List employees", description = "Lists all employees with optional role and active filters (ADMIN only)")
    @GetMapping
    public ResponseEntity<List<EmployeeResponse>> getAllEmployees(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(employeeService.getAllEmployees(role, active));
    }

    @Operation(summary = "Get employee by ID", description = "Returns an employee profile (ADMIN or self)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee found"),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Employee not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getEmployeeById(
            @PathVariable @Positive(message = "Employee ID must be positive") Long id) {
        return ResponseEntity.ok(employeeService.getEmployeeById(id));
    }

    @Operation(summary = "Create employee", description = "Creates a new employee account (ADMIN only)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Employee created"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Duplicate email", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.createEmployee(request));
    }

    @Operation(summary = "Update employee", description = "Updates employee profile, role, and active status (ADMIN only)")
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> updateEmployee(
            @PathVariable @Positive(message = "Employee ID must be positive") Long id,
            @Valid @RequestBody UpdateEmployeeRequest request) {
        return ResponseEntity.ok(employeeService.updateEmployee(id, request));
    }

    @Operation(summary = "Update employee role", description = "Changes an employee's role (ADMIN only)")
    @PatchMapping("/{id}/role")
    public ResponseEntity<EmployeeResponse> updateEmployeeRole(
            @PathVariable @Positive(message = "Employee ID must be positive") Long id,
            @Valid @RequestBody UpdateEmployeeRoleRequest request) {
        return ResponseEntity.ok(employeeService.updateEmployeeRole(id, request));
    }

    @Operation(summary = "Update employee activation status", description = "Activates or deactivates an employee account (ADMIN only)")
    @PatchMapping("/{id}/status")
    public ResponseEntity<EmployeeResponse> updateEmployeeStatus(
            @PathVariable @Positive(message = "Employee ID must be positive") Long id,
            @Valid @RequestBody UpdateEmployeeStatusRequest request) {
        return ResponseEntity.ok(employeeService.updateEmployeeStatus(id, request));
    }

    @Operation(summary = "Delete employee", description = "Deletes an employee without historical references (ADMIN only; returns 409 if referenced)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Employee deleted"),
            @ApiResponse(responseCode = "409", description = "Historical references exist", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(
            @PathVariable @Positive(message = "Employee ID must be positive") Long id) {
        employeeService.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }
}
