package com.meetingsummary.meeting_summary_agent.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.meetingsummary.meeting_summary_agent.model.MeetingSummary;
import com.meetingsummary.meeting_summary_agent.model.SummaryStatus;

@Repository
public interface MeetingSummaryRepository extends JpaRepository<MeetingSummary, Long> {

    Optional<MeetingSummary> findByMeeting_Id(Long meetingId);

    @EntityGraph(attributePaths = "meeting")
    Optional<MeetingSummary> findByMeeting_IdAndMeeting_UserId(Long meetingId, Long userId);

    @EntityGraph(attributePaths = "meeting")
    Optional<MeetingSummary> findByIdAndMeeting_UserId(Long id, Long userId);

    @EntityGraph(attributePaths = "meeting")
    List<MeetingSummary> findByMeeting_UserIdOrderByCreatedAtDesc(Long userId);

    long countByMeeting_UserIdAndStatus(Long userId, SummaryStatus status);
}