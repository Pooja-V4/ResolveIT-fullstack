package com.workdesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

/**
 * Immutable audit entity mapped to the {@code ticket_assignment_history} table.
 * Records every assignment, reassignment, and unassignment event.
 */
@Entity
@Table(name = "ticket_assignment_history")
public class TicketAssignmentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_history_id")
    private Long assignmentHistoryId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_agent_id")
    private Employee previousAgent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "new_agent_id")
    private Employee newAgent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by_employee_id", nullable = false)
    private Employee changedByEmployee;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    public TicketAssignmentHistory() {
    }

    public TicketAssignmentHistory(Ticket ticket,
                                   Employee previousAgent,
                                   Employee newAgent,
                                   Employee changedByEmployee,
                                   String remarks) {
        this.ticket = ticket;
        this.previousAgent = previousAgent;
        this.newAgent = newAgent;
        this.changedByEmployee = changedByEmployee;
        this.remarks = remarks;
    }

    @PrePersist
    protected void onCreate() {
        if (this.changedAt == null) {
            this.changedAt = LocalDateTime.now(ZoneOffset.UTC);
        }
    }

    public Long getAssignmentHistoryId() {
        return assignmentHistoryId;
    }

    public void setAssignmentHistoryId(Long assignmentHistoryId) {
        this.assignmentHistoryId = assignmentHistoryId;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public void setTicket(Ticket ticket) {
        this.ticket = ticket;
    }

    public Employee getPreviousAgent() {
        return previousAgent;
    }

    public void setPreviousAgent(Employee previousAgent) {
        this.previousAgent = previousAgent;
    }

    public Employee getNewAgent() {
        return newAgent;
    }

    public void setNewAgent(Employee newAgent) {
        this.newAgent = newAgent;
    }

    public Employee getChangedByEmployee() {
        return changedByEmployee;
    }

    public void setChangedByEmployee(Employee changedByEmployee) {
        this.changedByEmployee = changedByEmployee;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TicketAssignmentHistory other)) {
            return false;
        }
        return assignmentHistoryId != null && Objects.equals(assignmentHistoryId, other.assignmentHistoryId);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
