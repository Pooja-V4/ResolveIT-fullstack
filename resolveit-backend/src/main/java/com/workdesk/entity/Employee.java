package com.workdesk.entity;

import com.workdesk.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * JPA entity mapped to the {@code employees} table.
 * Represents employees, support agents, and administrators in WORKDESK.
 */
@Entity
@Table(name = "employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "employee_id")
    private Long employeeId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Role role;

    @Column(name = "is_active", nullable = false)
    private Boolean active = Boolean.TRUE;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @OneToMany(mappedBy = "employee", fetch = FetchType.LAZY)
    private List<Ticket> createdTickets = new ArrayList<>();

    @OneToMany(mappedBy = "assignedToEmployee", fetch = FetchType.LAZY)
    private List<Ticket> assignedTickets = new ArrayList<>();

    @OneToMany(mappedBy = "changedByEmployee", fetch = FetchType.LAZY)
    private List<TicketStatusHistory> statusHistoryRecords = new ArrayList<>();

    @OneToMany(mappedBy = "changedByEmployee", fetch = FetchType.LAZY)
    private List<TicketAssignmentHistory> assignmentHistoryRecords = new ArrayList<>();

    public Employee() {
    }

    public Employee(String name, String email, Role role, Boolean active) {
        this.name = name;
        this.email = email;
        this.role = role;
        this.active = active != null ? active : Boolean.TRUE;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public List<Ticket> getCreatedTickets() {
        return createdTickets;
    }

    public void setCreatedTickets(List<Ticket> createdTickets) {
        this.createdTickets = createdTickets;
    }

    public List<Ticket> getAssignedTickets() {
        return assignedTickets;
    }

    public void setAssignedTickets(List<Ticket> assignedTickets) {
        this.assignedTickets = assignedTickets;
    }

    public List<TicketStatusHistory> getStatusHistoryRecords() {
        return statusHistoryRecords;
    }

    public void setStatusHistoryRecords(List<TicketStatusHistory> statusHistoryRecords) {
        this.statusHistoryRecords = statusHistoryRecords;
    }

    public List<TicketAssignmentHistory> getAssignmentHistoryRecords() {
        return assignmentHistoryRecords;
    }

    public void setAssignmentHistoryRecords(List<TicketAssignmentHistory> assignmentHistoryRecords) {
        this.assignmentHistoryRecords = assignmentHistoryRecords;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Employee other)) {
            return false;
        }
        return employeeId != null && Objects.equals(employeeId, other.employeeId);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
