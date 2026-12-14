package com.Hospital.api.modules.followup.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.followup.service.IFollowUpReminderServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/patients/follow-ups")
@PreAuthorize("hasRole('ROLE_USER')")
public class FollowUpReminderController {
    private final IFollowUpReminderServices followUpReminderServices;

    public FollowUpReminderController(IFollowUpReminderServices followUpReminderServices) {
        this.followUpReminderServices = followUpReminderServices;
    }

    @GetMapping
    public ResponseEntity<?> getMyFollowUps(@RequestHeader("Authorization") String authorization) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get follow-up reminders successfully",
                followUpReminderServices.getMyReminders(authorization)));
    }
}
