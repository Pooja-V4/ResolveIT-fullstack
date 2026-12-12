package com.workdesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * JPA lookup entity mapped to the {@code ticket_statuses} table.
 */
@Entity
@Table(name = "ticket_statuses")
public class TicketStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "status_id")
    private Long statusId;

    @Column(name = "status_name", nullable = false, unique = true, length = 30)
    private String statusName;

    @OneToMany(mappedBy = "status", fetch = FetchType.LAZY)
    private List<Ticket> tickets = new ArrayList<>();

    @OneToMany(mappedBy = "previousStatus", fetch = FetchType.LAZY)
    private List<TicketStatusHistory> previousStatusHistoryRecords = new ArrayList<>();

    @OneToMany(mappedBy = "newStatus", fetch = FetchType.LAZY)
    private List<TicketStatusHistory> newStatusHistoryRecords = new ArrayList<>();

    public TicketStatus() {
    }

    public TicketStatus(String statusName) {
        this.statusName = statusName;
    }

    public Long getStatusId() {
        return statusId;
    }

    public void setStatusId(Long statusId) {
        this.statusId = statusId;
    }

    public String getStatusName() {
        return statusName;
    }

    public void setStatusName(String statusName) {
        this.statusName = statusName;
    }

    public List<Ticket> getTickets() {
        return tickets;
    }

    public void setTickets(List<Ticket> tickets) {
        this.tickets = tickets;
    }

    public List<TicketStatusHistory> getPreviousStatusHistoryRecords() {
        return previousStatusHistoryRecords;
    }

    public void setPreviousStatusHistoryRecords(List<TicketStatusHistory> previousStatusHistoryRecords) {
        this.previousStatusHistoryRecords = previousStatusHistoryRecords;
    }

    public List<TicketStatusHistory> getNewStatusHistoryRecords() {
        return newStatusHistoryRecords;
    }

    public void setNewStatusHistoryRecords(List<TicketStatusHistory> newStatusHistoryRecords) {
        this.newStatusHistoryRecords = newStatusHistoryRecords;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TicketStatus other)) {
            return false;
        }
        return statusId != null && Objects.equals(statusId, other.statusId);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
