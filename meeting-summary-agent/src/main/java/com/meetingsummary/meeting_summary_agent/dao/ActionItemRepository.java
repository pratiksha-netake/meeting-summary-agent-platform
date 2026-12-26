package com.meetingsummary.meeting_summary_agent.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.meetingsummary.meeting_summary_agent.model.ActionItem;
import com.meetingsummary.meeting_summary_agent.model.ActionItemStatus;

@Repository
public interface ActionItemRepository extends JpaRepository<ActionItem, Long> {

    @EntityGraph(attributePaths = "meeting")
    List<ActionItem> findByMeeting_UserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = "meeting")
    List<ActionItem> findByMeeting_UserIdAndStatusOrderByCreatedAtDesc(
            Long userId,
            ActionItemStatus status
    );

    @EntityGraph(attributePaths = "meeting")
    List<ActionItem> findByMeeting_IdAndMeeting_UserIdOrderByCreatedAtDesc(
            Long meetingId,
            Long userId
    );

    @EntityGraph(attributePaths = "meeting")
    Optional<ActionItem> findByIdAndMeeting_UserId(Long id, Long userId);

    long countByMeeting_UserId(Long userId);

    long countByMeeting_UserIdAndStatus(Long userId, ActionItemStatus status);
}