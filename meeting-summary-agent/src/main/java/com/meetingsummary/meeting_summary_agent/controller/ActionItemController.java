package com.meetingsummary.meeting_summary_agent.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.meetingsummary.meeting_summary_agent.dto.ActionItemRequest;
import com.meetingsummary.meeting_summary_agent.dto.ActionItemResponse;
import com.meetingsummary.meeting_summary_agent.service.ActionItemService;

@RestController
@RequestMapping("/api/action-items")
@Tag(name = "Action Items", description = "List, assign, update status, and delete meeting action items")
public class ActionItemController {

    private final ActionItemService actionItemService;

    public ActionItemController(ActionItemService actionItemService) {
        this.actionItemService = actionItemService;
    }

    @Operation(summary = "List action items (optionally filter by status or meetingId)")
    @GetMapping
    public ResponseEntity<List<ActionItemResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long meetingId) {
        return ResponseEntity.ok(actionItemService.getActionItems(status, meetingId));
    }

    @Operation(summary = "Create and assign a new action item")
    @PostMapping
    public ResponseEntity<ActionItemResponse> create(@Valid @RequestBody ActionItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(actionItemService.createActionItem(request));
    }

    @Operation(summary = "Update an action item's status (PENDING, IN_PROGRESS, COMPLETED)")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ActionItemResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        return ResponseEntity.ok(actionItemService.updateStatus(id, status));
    }

    @Operation(summary = "Delete an action item")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        actionItemService.deleteActionItem(id);
        return ResponseEntity.noContent().build();
    }
}