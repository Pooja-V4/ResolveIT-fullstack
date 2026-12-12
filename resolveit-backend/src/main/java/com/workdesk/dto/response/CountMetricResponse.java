package com.workdesk.dto.response;

/**
 * Generic label/count pair returned by dashboard grouping endpoints.
 */
public record CountMetricResponse(
        String label,
        long count
) {
}
