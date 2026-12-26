package com.meetingsummary.meeting_summary_agent.service;

import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.meetingsummary.meeting_summary_agent.dao.ActionItemRepository;
import com.meetingsummary.meeting_summary_agent.dto.ActionItemRequest;
import com.meetingsummary.meeting_summary_agent.dto.ActionItemResponse;
import com.meetingsummary.meeting_summary_agent.exception.ResourceNotFoundException;
import com.meetingsummary.meeting_summary_agent.model.ActionItem;
import com.meetingsummary.meeting_summary_agent.model.ActionItemStatus;
import com.meetingsummary.meeting_summary_agent.model.Meeting;
import com.meetingsummary.meeting_summary_agent.security.CurrentUserService;

@Service
@Transactional
public class ActionItemService {

    private static final Logger log = LoggerFactory.getLogger(ActionItemService.class);

    private final ActionItemRepository actionItemRepository;
    private final MeetingService meetingService;
    private final CurrentUserService currentUserService;

    public ActionItemService(
            ActionItemRepository actionItemRepository,
            MeetingService meetingService,
            CurrentUserService currentUserService) {

        this.actionItemRepository = actionItemRepository;
        this.meetingService = meetingService;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<ActionItemResponse> getActionItems(String statusFilter, Long meetingId) {
        Long userId = currentUserService.getCurrentUserId();

        List<ActionItem> items;
        if (meetingId != null) {
            items = actionItemRepository.findByMeeting_IdAndMeeting_UserIdOrderByCreatedAtDesc(meetingId, userId);
        } else if (StringUtils.hasText(statusFilter)) {
            ActionItemStatus status = parseStatus(statusFilter);
            items = actionItemRepository.findByMeeting_UserIdAndStatusOrderByCreatedAtDesc(userId, status);
        } else {
            items = actionItemRepository.findByMeeting_UserIdOrderByCreatedAtDesc(userId);
        }

        return items.stream().map(this::toResponse).toList();
    }

    public ActionItemResponse createActionItem(ActionItemRequest request) {
        Meeting meeting = meetingService.getMeetingEntity(request.meetingId());

        ActionItem item = new ActionItem(
                meeting,
                request.task().trim(),
                request.assignedTo().trim()
        );

        ActionItem saved = actionItemRepository.save(item);
        log.info("Action item created: actionItemId={}, meetingId={}", saved.getId(), meeting.getId());
        return toResponse(saved);
    }

    public ActionItemResponse updateStatus(Long id, String statusText) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid action item ID");
        }
        ActionItemStatus status = parseStatus(statusText);
        Long userId = currentUserService.getCurrentUserId();

        ActionItem item = actionItemRepository.findByIdAndMeeting_UserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Action item not found"));

        item.setStatus(status);
        ActionItem updated = actionItemRepository.save(item);
        log.info("Action item updated: actionItemId={}, status={}", id, status);
        return toResponse(updated);
    }

    public void deleteActionItem(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid action item ID");
        }
        Long userId = currentUserService.getCurrentUserId();

        ActionItem item = actionItemRepository.findByIdAndMeeting_UserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Action item not found"));

        actionItemRepository.delete(item);
        log.info("Action item deleted: actionItemId={}", id);
    }

    private ActionItemStatus parseStatus(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw new IllegalArgumentException("Action item status is required");
        }
        try {
            return ActionItemStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid status. Allowed values: PENDING, IN_PROGRESS, COMPLETED");
        }
    }

    private ActionItemResponse toResponse(ActionItem item) {
        Meeting meeting = item.getMeeting();
        return new ActionItemResponse(
                item.getId(),
                meeting.getId(),
                meeting.getTitle(),
                item.getTask(),
                item.getAssignedTo(),
                item.getStatus().name(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}