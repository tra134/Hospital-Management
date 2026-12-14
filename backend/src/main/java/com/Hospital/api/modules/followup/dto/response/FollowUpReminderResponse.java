package com.Hospital.api.modules.followup.dto.response;

import com.Hospital.api.modules.followup.constant.FollowUpSource;
import com.Hospital.api.modules.followup.constant.FollowUpState;
import com.Hospital.api.modules.followup.entity.FollowUpReminder;

import java.time.LocalDate;
import java.util.UUID;

public record FollowUpReminderResponse(
        UUID followUpReminderId,
        UUID patientProfileId,
        String patientName,
        LocalDate followUpDate,
        String departmentName,
        String doctorName,
        FollowUpSource sourceType,
        FollowUpState state
) {
    public static FollowUpReminderResponse from(FollowUpReminder reminder) {
        return new FollowUpReminderResponse(
                reminder.getFollowUpReminderId(),
                reminder.getPatientProfile().getPatientProfileId(),
                reminder.getPatientProfile().getFullName(),
                reminder.getFollowUpDate(),
                reminder.getDepartmentName(),
                reminder.getDoctorName(),
                reminder.getSourceType(),
                reminder.getState()
        );
    }
}
