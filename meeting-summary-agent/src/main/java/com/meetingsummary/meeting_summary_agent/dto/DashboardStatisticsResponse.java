package com.meetingsummary.meeting_summary_agent.dto;

public record DashboardStatisticsResponse(
        long totalMeetings,
        long totalSummaries,
        long totalActionItems,
        long pendingActions,
        long inProgressActions,
        long completedActions,
        long recentMeetings
) {
}