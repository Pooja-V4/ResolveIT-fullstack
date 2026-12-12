package com.workdesk.repository;

import com.workdesk.entity.Employee;
import com.workdesk.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Employee} entities.
 */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndEmployeeIdNot(String email, Long employeeId);

    List<Employee> findByRoleAndActiveTrue(Role role);

    List<Employee> findByActiveTrue();

    boolean existsByEmployeeIdAndActiveTrue(Long employeeId);
}
