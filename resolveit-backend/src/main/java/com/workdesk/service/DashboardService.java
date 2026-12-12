package com.workdesk.service;

import com.workdesk.dto.response.CountMetricResponse;
import com.workdesk.dto.response.DashboardSummaryResponse;

import java.util.List;

/**
 * Service contract for role-scoped dashboard analytics and aggregations.
 */
public interface DashboardService {

    DashboardSummaryResponse getSummary();

    List<CountMetricResponse> getStatusCounts();

    List<CountMetricResponse> getPriorityCounts();

    List<CountMetricResponse> getCategoryCounts();
}
