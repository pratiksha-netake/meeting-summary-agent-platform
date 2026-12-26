package com.meetingsummary.meeting_summary_agent.dao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.meetingsummary.meeting_summary_agent.model.Meeting;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    List<Meeting> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Meeting> findByUserIdAndTitleContainingIgnoreCaseOrderByCreatedAtDesc(
            Long userId,
            String keyword
    );

    Optional<Meeting> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndCreatedAtAfter(Long userId, Instant date);
}