package com.meetingsummary.meeting_summary_agent.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.meetingsummary.meeting_summary_agent.dao.ActionItemRepository;
import com.meetingsummary.meeting_summary_agent.dao.MeetingRepository;
import com.meetingsummary.meeting_summary_agent.dao.MeetingSummaryRepository;
import com.meetingsummary.meeting_summary_agent.dto.DashboardStatisticsResponse;
import com.meetingsummary.meeting_summary_agent.model.ActionItemStatus;
import com.meetingsummary.meeting_summary_agent.model.SummaryStatus;
import com.meetingsummary.meeting_summary_agent.security.CurrentUserService;

@Service
@Transactional(readOnly = true)
public class DashboardStatisticsService {

    private final MeetingRepository meetingRepository;
    private final MeetingSummaryRepository meetingSummaryRepository;
    private final ActionItemRepository actionItemRepository;
    private final CurrentUserService currentUserService;

    public DashboardStatisticsService(
            MeetingRepository meetingRepository,
            MeetingSummaryRepository meetingSummaryRepository,
            ActionItemRepository actionItemRepository,
            CurrentUserService currentUserService) {

        this.meetingRepository = meetingRepository;
        this.meetingSummaryRepository = meetingSummaryRepository;
        this.actionItemRepository = actionItemRepository;
        this.currentUserService = currentUserService;
    }

    public DashboardStatisticsResponse getStatistics() {
        Long userId = currentUserService.getCurrentUserId();

        long totalMeetings = meetingRepository.countByUserId(userId);
        long totalSummaries = meetingSummaryRepository.countByMeeting_UserIdAndStatus(
                userId, SummaryStatus.COMPLETED);
        long totalActions = actionItemRepository.countByMeeting_UserId(userId);
        long pendingActions = actionItemRepository.countByMeeting_UserIdAndStatus(
                userId, ActionItemStatus.PENDING);
        long inProgressActions = actionItemRepository.countByMeeting_UserIdAndStatus(
                userId, ActionItemStatus.IN_PROGRESS);
        long completedActions = actionItemRepository.countByMeeting_UserIdAndStatus(
                userId, ActionItemStatus.COMPLETED);
        long recentMeetings = meetingRepository.countByUserIdAndCreatedAtAfter(
                userId, Instant.now().minus(7, ChronoUnit.DAYS));

        return new DashboardStatisticsResponse(
                totalMeetings,
                totalSummaries,
                totalActions,
                pendingActions,
                inProgressActions,
                completedActions,
                recentMeetings
        );
    }
}